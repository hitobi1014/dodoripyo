package com.dodoripyo.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.dodoripyo.app.data.repository.HistoryRepository
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.PracticeReminder
import com.dodoripyo.app.domain.progress.CharacterCalculator
import com.dodoripyo.app.domain.progress.ReminderCalculator
import com.dodoripyo.app.domain.progress.ReminderUsage
import com.dodoripyo.app.domain.progress.toSessionRecord
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * 연습 알림을 다음 한 번만 예약하고, 울리면 보낼지 정한 뒤 그다음을 예약한다.
 * 몇 분 늦어도 되므로 권한이 필요 없는 부정확 알람을 쓴다.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val historyRepository: HistoryRepository,
    private val sessionRepository: SessionRepository,
    private val visibility: AppVisibility,
    private val notifier: ReminderNotifier,
    private val clock: Clock
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val alarms get() = context.getSystemService(AlarmManager::class.java)

    fun start() {
        val reminder = settingsRepository.settings.map { it.reminder }.distinctUntilChanged()
        scope.launch {
            combine(reminder, settingsRepository.reminderUsage, ::Pair).collect { (value, usage) ->
                schedule(value, usage)
            }
        }
        scope.launch {
            visibility.isVisible.filter { it }.collect {
                notifier.cancel()
                settingsRepository.markOpened(clock.millis())
            }
        }
    }

    /** 재부팅하거나 휴대폰의 시각이 바뀌면 알람이 사라지거나 어긋난다. */
    suspend fun reschedule() =
        schedule(settingsRepository.settings.first().reminder, settingsRepository.reminderUsage.first())

    suspend fun onAlarm() {
        send()
        reschedule()
    }

    private suspend fun send() {
        // 앱을 쓰는 중이거나 연습 중이면 떠올려 줄 필요가 없다.
        if (visibility.isVisible.value || sessionRepository.observeActive().first() != null) return
        val settings = settingsRepository.settings.first()
        val sessions = historyRepository.observeRecords().first().map { it.toSessionRecord() }
        val message = ReminderCalculator(clock).message(
            settings.reminder,
            settingsRepository.reminderUsage.first(),
            sessions,
            settings.streakMinMinutes
        ) ?: return
        val icon = CharacterCalculator(clock).character(sessions, settings.streakMinMinutes, settings.homeIcon).icon
        if (notifier.show(message, icon, LocalDate.now(clock))) settingsRepository.markReminderSent(clock.millis())
    }

    private fun schedule(reminder: PracticeReminder, usage: ReminderUsage) {
        val at = ReminderCalculator(clock).nextAt(reminder, usage)
        if (at == null) {
            alarms.cancel(alarmIntent())
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent())
        }
    }

    private fun alarmIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_REMIND),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}
