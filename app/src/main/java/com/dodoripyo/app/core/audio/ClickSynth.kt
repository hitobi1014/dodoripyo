package com.dodoripyo.app.core.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** 메트로놈 클릭 소리를 미리 합성한다. 재생 중에는 만들어 둔 배열을 섞기만 한다. */
object ClickSynth {
    const val CLICK_FREQUENCY_HZ = 1500.0
    const val CLICK_DURATION_MS = 30
    private const val AMPLITUDE = 0.8
    private const val DECAY_PER_SECOND = 150.0

    fun createClick(sampleRate: Int): ShortArray {
        val length = sampleRate * CLICK_DURATION_MS / 1000
        return ShortArray(length) { i ->
            val t = i.toDouble() / sampleRate
            val value = sin(2 * PI * CLICK_FREQUENCY_HZ * t) * exp(-DECAY_PER_SECOND * t) * AMPLITUDE
            (value * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
