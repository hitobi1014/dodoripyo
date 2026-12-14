package com.dodoripyo.app.core.audio

import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** 기준음으로 들려줄 사인파. 처음과 끝을 서서히 바꿔 튀는 소리를 없앤다. */
object ReferenceToneSynth {
    private const val DURATION_MS = 1500
    private const val FADE_MS = 20
    private const val AMPLITUDE = 0.5 * Short.MAX_VALUE

    fun create(frequency: Int, sampleRate: Int): ShortArray {
        val size = sampleRate * DURATION_MS / 1000
        val fade = sampleRate * FADE_MS / 1000
        return ShortArray(size) {
            val gain = minOf(1.0, it.toDouble() / fade, (size - 1 - it).toDouble() / fade)
            (AMPLITUDE * gain * sin(2 * PI * frequency * it / sampleRate)).roundToInt().toShort()
        }
    }
}
