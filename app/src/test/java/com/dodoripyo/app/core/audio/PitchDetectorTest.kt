package com.dodoripyo.app.core.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PitchDetectorTest {
    private val detector = PitchDetector()
    private val sampleRates = listOf(44_100, 48_000)

    private fun sine(frequency: Double, sampleRate: Int, amplitude: Float = 0.5f, phase: Double = 0.0) =
        FloatArray(PitchDetector.BUFFER_SIZE) {
            amplitude * sin(2 * PI * frequency * it / sampleRate + phase).toFloat()
        }

    private fun assertDetects(frequency: Double, samples: FloatArray, sampleRate: Int) {
        val pitch = detector.detect(samples, sampleRate)
        assertNotNull("$frequency Hz, $sampleRate: 감지 실패", pitch)
        val cents = 1200 * log2(requireNotNull(pitch).frequency / frequency)
        assertTrue("$frequency Hz, $sampleRate: $cents 센트", abs(cents) <= 2.0)
        assertTrue(pitch.confidence > 0.9)
    }

    @Test
    fun `E2부터 E6까지 사인파는 2센트 안으로 나온다`() {
        for (sampleRate in sampleRates) {
            for (frequency in listOf(82.41, 110.0, 440.0, 1318.5)) {
                for (phase in listOf(0.0, 1.0, 2.5)) {
                    assertDetects(frequency, sine(frequency, sampleRate, phase = phase), sampleRate)
                }
            }
        }
    }

    @Test
    fun `E2에서 E6 사이의 모든 반음이 2센트 안으로 나온다`() {
        for (sampleRate in sampleRates) {
            for (midi in 40..88) {
                val frequency = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
                assertDetects(frequency, sine(frequency, sampleRate), sampleRate)
            }
        }
    }

    @Test
    fun `배음이 센 소리도 기본음을 찾는다`() {
        val fundamental = sine(110.0, 48_000, amplitude = 0.2f)
        val octave = sine(220.0, 48_000, amplitude = 0.4f)
        val samples = FloatArray(fundamental.size) { fundamental[it] + octave[it] }

        assertDetects(110.0, samples, 48_000)
    }

    @Test
    fun `무음은 null이다`() {
        assertNull(detector.detect(FloatArray(PitchDetector.BUFFER_SIZE), 48_000))
    }

    @Test
    fun `기준보다 작은 소리는 null이다`() {
        assertNull(detector.detect(sine(440.0, 48_000, amplitude = 0.005f), 48_000))
    }

    @Test
    fun `잡음은 null이다`() {
        val random = Random(1)
        repeat(20) {
            val noise = FloatArray(PitchDetector.BUFFER_SIZE) { random.nextFloat() - 0.5f }
            assertNull(detector.detect(noise, 48_000))
        }
    }

    @Test
    fun `앞의 결과가 다음 계산에 남지 않는다`() {
        detector.detect(sine(440.0, 48_000), 48_000)

        assertDetects(82.41, sine(82.41, 48_000), 48_000)
    }

    @Test
    fun `버퍼 크기는 4096이다`() {
        assertEquals(4096, PitchDetector.BUFFER_SIZE)
    }
}
