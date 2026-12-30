package com.dodoripyo.app.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.dodoripyo.app.MainActivity
import com.dodoripyo.app.R
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.domain.model.SessionClock
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 진행 중 세션의 고정 알림과 휴식 끝·세트 타이머 끝 알림. 서비스를 띄우지 않는다(D8 ①).
 * 시간은 알림의 크로노미터가 세고, 휴식 카운트다운 알림은 끝나는 시각에 시스템이 지운다.
 */
@Singleton
class SessionNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: SessionRepository,
    private val engine: MetronomeEngine,
    private val visibility: AppVisibility,
    private val alert: PracticeAlert,
    private val time: Clock
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val refreshes = MutableStateFlow(0)
    private val manager get() = context.getSystemService(NotificationManager::class.java)

    fun start() {
        val clock = repository.observeActive().map { it?.clock }.distinctUntilChanged()
        scope.launch {
            // 앱을 드나들 때도 다시 띄워, 지워졌거나 권한이 새로 생긴 알림을 살린다.
            combine(clock, visibility.isVisible, refreshes) { value, _, _ -> value }.collectLatest { show(it) }
        }
        scope.launch {
            clock.collectLatest { alertAtRestEnd(it) }
        }
        scope.launch { watchSetTimer(clock.map { value -> value?.let(::setTimerAlertAt) }.distinctUntilChanged()) }
    }

    /** 알림 권한을 받은 뒤 다시 띄운다. */
    fun refresh() = refreshes.update { it + 1 }

    private suspend fun alertAtRestEnd(clock: SessionClock?) {
        val endsAt = clock?.restEndsAt ?: return
        delay(restAlertDelay(clock, time.millis()) ?: return)
        // 절전으로 늦게 깨어난 경우는 울리지 않는다.
        if (!isAlertOnTime(endsAt, time.millis())) return
        if (canAlert()) alert.playRestEnd()
    }

    private suspend fun watchSetTimer(ends: Flow<Long?>) = coroutineScope {
        var job: Job? = null
        var dueAt: Long? = null
        ends.collect { endsAt ->
            // 시간이 다 되면 화면이 세트를 체크하며 타이머를 지운다. 이미 울릴 때가 된 알림은 끊지 않는다.
            val due = dueAt
            if (due == null || time.millis() < due) job?.cancel()
            dueAt = endsAt
            job = endsAt?.let { launch { alertAtSetTimerEnd(it) } }
        }
    }

    private suspend fun alertAtSetTimerEnd(endsAt: Long) {
        delay(alertDelay(endsAt, time.millis()) ?: return)
        if (isAlertOnTime(endsAt, time.millis()) && canAlert()) alert.playSetEnd()
    }

    private fun canAlert() = visibility.isVisible.value || engine.state.value.isPlaying

    private fun show(clock: SessionClock?) {
        if (clock == null) {
            manager.cancel(SESSION_ID)
            manager.cancel(REST_ID)
            return
        }
        if (!canNotify()) return
        createChannel()
        val now = time.millis()
        val notice = sessionNotice(clock, now)
        manager.notify(SESSION_ID, sessionNotification(notice))
        val restEndsAt = notice.restEndsAt
        if (restEndsAt == null) manager.cancel(REST_ID) else manager.notify(REST_ID, restNotification(restEndsAt, now))
    }

    private fun canNotify(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    private fun sessionNotification(notice: SessionNotice): Notification {
        val builder = builder(context.getString(R.string.session_title), GROUP_SESSION)
        if (notice.isPaused) {
            val seconds = notice.elapsedMs / 1000
            val time = String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)
            builder.setContentText(context.getString(R.string.notification_session_paused, time))
                .setShowWhen(false)
        } else {
            builder.setUsesChronometer(true).setWhen(notice.elapsedBase).setShowWhen(true)
        }
        return builder.build()
    }

    private fun restNotification(endsAt: Long, now: Long): Notification =
        builder(context.getString(R.string.notification_rest_title), GROUP_REST)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(endsAt)
            .setShowWhen(true)
            .setTimeoutAfter(endsAt - now)
            .build()

    private fun builder(title: String, group: String): NotificationCompat.Builder {
        val open = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_OPEN_SESSION, true)
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_session)
            .setContentTitle(title)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    REQUEST_OPEN_SESSION,
                    open,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            // 한 묶음으로 접히면 시간이 가려지므로 따로 보이게 한다.
            .setGroup(group)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
    }

    private fun createChannel() {
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_practice),
                NotificationManager.IMPORTANCE_LOW
            )
        )
    }

    private companion object {
        const val CHANNEL_ID = "practice"
        const val SESSION_ID = 2
        const val REST_ID = 3
        const val REQUEST_OPEN_SESSION = 1
        const val GROUP_SESSION = "session"
        const val GROUP_REST = "rest"
    }
}
