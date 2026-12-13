package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.ClickSound
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** 메트로놈 소리를 미리 합성한다. 재생 중에는 만들어 둔 배열을 섞기만 한다. */
object ClickSynth {
    private const val ACCENT_PITCH = 1.5
    private const val FADE_MS = 2

    private class Tone(
        val frequencyHz: Double,
        val durationMs: Int,
        val decayPerSecond: Double,
        val overtone: Double = 0.0
    )

    private val click = Tone(frequencyHz = 1500.0, durationMs = 30, decayPerSecond = 150.0)
    private val wood = Tone(frequencyHz = 800.0, durationMs = 40, decayPerSecond = 110.0, overtone = 0.5)
    private val beep = Tone(frequencyHz = 1000.0, durationMs = 50, decayPerSecond = 8.0)

    // 카우벨은 아직 만들지 않아 클릭으로 대신한다.
    private fun toneOf(sound: ClickSound) = when (sound) {
        ClickSound.CLICK, ClickSound.COWBELL -> click
        ClickSound.WOOD -> wood
        ClickSound.ELECTRONIC -> beep
    }

    fun create(sound: ClickSound, level: ClickLevel, sampleRate: Int): ShortArray {
        val tone = toneOf(sound)
        val frequency = if (level == ClickLevel.ACCENT) tone.frequencyHz * ACCENT_PITCH else tone.frequencyHz
        val amplitude = when (level) {
            ClickLevel.ACCENT -> 0.9
            ClickLevel.BEAT -> 0.7
            ClickLevel.SUBDIVISION -> 0.35
        }
        val length = sampleRate * tone.durationMs / 1000
        val fade = sampleRate * FADE_MS / 1000
        return ShortArray(length) { i ->
            val t = i.toDouble() / sampleRate
            val wave = sin(2 * PI * frequency * t) + tone.overtone * sin(2 * PI * frequency * 2.7 * t)
            // 끝이 뚝 끊기며 나는 잡음을 막는다.
            val release = min(1.0, (length - 1 - i).toDouble() / fade)
            val value = wave / (1 + tone.overtone) * exp(-tone.decayPerSecond * t) * release * amplitude
            (value * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
