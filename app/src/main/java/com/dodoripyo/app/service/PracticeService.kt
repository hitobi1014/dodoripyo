package com.dodoripyo.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.dodoripyo.app.R
import com.dodoripyo.app.core.audio.MetronomeEngine
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 메트로놈이 울리는 동안만 Foreground Service(mediaPlayback)로 떠서, 화면이 꺼지거나
 * 앱이 백그라운드로 가도 재생이 이어지게 한다. 알림의 정지 버튼으로 끌 수 있다.
 * 엔진 인스턴스는 앱 전체에서 하나(싱글톤)이며 화면과 이 서비스가 같은 것을 쓴다.
 */
@AndroidEntryPoint
class PracticeService : Service() {
    @Inject
    lateinit var engine: MetronomeEngine

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watchJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> play()
            else -> shutdown()
        }
        return START_NOT_STICKY
    }

    private fun play() {
        createChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        // 엔진이 기본과 폴리리듬을 갈아타며 잠깐 멈출 때 서비스가 내려가지 않게 먼저 끊는다.
        watchJob?.cancel()
        engine.start()
        // 엔진이 스스로 멈추는 경우(구간의 끝, AudioTrack 오류 등)에도 서비스를 내린다.
        watchJob = scope.launch {
            engine.state.first { !it.isPlaying }
            shutdown()
        }
    }

    private fun shutdown() {
        watchJob?.cancel()
        engine.stop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        engine.stop()
        scope.cancel()
        super.onDestroy()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_metronome),
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openApp = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }
        val stop = PendingIntent.getService(
            this,
            0,
            Intent(this, PracticeService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_play)
            .setContentTitle(getString(R.string.notification_metronome_title))
            .setContentText(getString(R.string.notification_metronome_text))
            .setContentIntent(openApp)
            .addAction(0, getString(R.string.metronome_stop), stop)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        const val ACTION_PLAY = "com.dodoripyo.app.action.PLAY_METRONOME"
        const val ACTION_STOP = "com.dodoripyo.app.action.STOP_METRONOME"
        private const val CHANNEL_ID = "metronome"
        private const val NOTIFICATION_ID = 1
    }
}
