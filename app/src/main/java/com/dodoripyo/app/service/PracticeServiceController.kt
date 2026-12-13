package com.dodoripyo.app.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** ViewModel이 [PracticeService]를 켜고 끄는 통로. 화면이 보일 때(포그라운드)만 호출한다. */
@Singleton
class PracticeServiceController @Inject constructor(@param:ApplicationContext private val context: Context) {
    fun startMetronome() {
        ContextCompat.startForegroundService(context, intent(PracticeService.ACTION_PLAY))
    }

    fun stopMetronome() {
        context.startService(intent(PracticeService.ACTION_STOP))
    }

    private fun intent(action: String) = Intent(context, PracticeService::class.java).setAction(action)
}
