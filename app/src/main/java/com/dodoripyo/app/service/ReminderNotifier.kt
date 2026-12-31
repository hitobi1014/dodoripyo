package com.dodoripyo.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.dodoripyo.app.MainActivity
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.levelBitmap
import com.dodoripyo.app.core.designsystem.levelIconName
import com.dodoripyo.app.domain.progress.LevelIcon
import com.dodoripyo.app.domain.progress.ReminderMessage
import com.dodoripyo.app.domain.progress.rotatedByDay
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject

/** 캐릭터가 보내는 연습 알림을 띄우고 지운다. */
class ReminderNotifier @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val manager get() = context.getSystemService(NotificationManager::class.java)

    /** 띄웠으면 true. 휴대폰에서 알림을 꺼 두었으면 띄우지 않는다. */
    fun show(message: ReminderMessage, icon: LevelIcon, today: LocalDate): Boolean {
        createChannel()
        if (!canShow()) return false
        val text = text(message, today)
        val size = context.resources.getDimensionPixelSize(android.R.dimen.notification_large_icon_width)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_music_note)
            .setLargeIcon(levelBitmap(context, icon, size))
            .setContentTitle(levelIconName(context, icon))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openHome())
            .setAutoCancel(true)
            .build()
        manager.notify(REMINDER_ID, notification)
        return true
    }

    fun cancel() = manager.cancel(REMINDER_ID)

    private fun canShow(): Boolean = manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE

    private fun text(message: ReminderMessage, today: LocalDate): String = when (message) {
        ReminderMessage.Daily -> line(R.array.reminder_daily, today)
        is ReminderMessage.KeepStreak -> line(R.array.reminder_streak, today, message.minutes, message.day)
        ReminderMessage.Rest -> line(R.array.reminder_rest, today)
    }

    private fun line(id: Int, today: LocalDate, vararg args: Any): String =
        rotatedByDay(context.resources.getStringArray(id).toList(), today.toEpochDay()).first().format(*args)

    private fun openHome(): PendingIntent = PendingIntent.getActivity(
        context,
        REQUEST_OPEN_HOME,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_OPEN_HOME, true),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun createChannel() {
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.settings_reminder),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }

    private companion object {
        const val CHANNEL_ID = "reminder"
        const val REMINDER_ID = 4
        const val REQUEST_OPEN_HOME = 2
    }
}
