package com.dodoripyo.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** 연습 알림의 알람과, 알람을 다시 예약해야 하는 시스템 방송(재부팅, 앱 업데이트, 시각 변경)을 받는다. */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {
    @Inject
    lateinit var scheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val isAlarm = intent.action == ACTION_REMIND
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (isAlarm) scheduler.onAlarm() else scheduler.reschedule()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.dodoripyo.app.action.REMIND"
    }
}
