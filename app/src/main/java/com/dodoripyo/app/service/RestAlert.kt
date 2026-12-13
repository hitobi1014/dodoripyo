package com.dodoripyo.app.service

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.delay

private const val TONE_MS = 400
private const val TONE_VOLUME = 80

/** 휴식이 끝났음을 진동과 짧은 소리로 알린다. 다른 앱 소리는 멈추지 않는다(D7). */
class RestAlert @Inject constructor(@param:ApplicationContext private val context: Context) {
    @Suppress("DEPRECATION")
    suspend fun play() {
        context.getSystemService(Vibrator::class.java)
            ?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 150, 250), -1))
        // 소리 장치를 못 열면 진동만 한다.
        val tone = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME)
        } catch (_: RuntimeException) {
            return
        }
        try {
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, TONE_MS)
            delay(TONE_MS.toLong())
        } finally {
            tone.release()
        }
    }
}
