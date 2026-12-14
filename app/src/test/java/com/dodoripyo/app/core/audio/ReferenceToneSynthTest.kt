package com.dodoripyo.app.core.audio

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReferenceToneSynthTest {
    @Test
    fun `요청한 주파수의 사인파를 만든다`() {
        for (a4Hz in listOf(430, 442, 450)) {
            val samples = ReferenceToneSynth.create(a4Hz, 48_000)
            val middle = FloatArray(PitchDetector.BUFFER_SIZE) { samples[10_000 + it] / 32_768f }

            val pitch = requireNotNull(PitchDetector().detect(middle, 48_000))

            assertEquals(a4Hz.toDouble(), pitch.frequency, 0.2)
        }
    }

    @Test
    fun `처음과 끝은 조용하게 시작하고 끝난다`() {
        val samples = ReferenceToneSynth.create(440, 48_000)

        assertEquals(72_000, samples.size)
        assertEquals(0, samples.first().toInt())
        assertEquals(0, samples.last().toInt())
        assertTrue(samples.take(100).all { abs(it.toInt()) < 2_000 })
    }
}
