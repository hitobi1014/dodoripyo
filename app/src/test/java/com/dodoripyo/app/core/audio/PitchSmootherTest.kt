package com.dodoripyo.app.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PitchSmootherTest {
    private fun PitchSmoother.addAll(vararg values: Double?): Double? = values.map { add(it) }.last()

    @Test
    fun `값이 없으면 null이다`() {
        assertNull(PitchSmoother().add(null))
    }

    @Test
    fun `모인 값의 중앙값을 낸다`() {
        val smoother = PitchSmoother(size = 5)

        assertEquals(440.0, smoother.addAll(440.0)!!, 0.0)
        assertEquals(441.0, smoother.addAll(442.0)!!, 0.0)
        assertEquals(441.0, smoother.addAll(441.0)!!, 0.0)
    }

    @Test
    fun `한 번 튄 값은 결과에 드러나지 않는다`() {
        val smoother = PitchSmoother(size = 5)

        assertEquals(440.0, smoother.addAll(440.0, 440.0, 880.0, 440.0, 440.0)!!, 0.0)
    }

    @Test
    fun `오래된 값은 밀려난다`() {
        val smoother = PitchSmoother(size = 3)

        assertEquals(330.0, smoother.addAll(440.0, 440.0, 440.0, 330.0, 330.0)!!, 0.0)
    }

    @Test
    fun `잠깐 놓치면 앞 값을 유지하고 이어지면 비운다`() {
        val smoother = PitchSmoother(maxMisses = 3)

        assertEquals(440.0, smoother.addAll(440.0, null, null)!!, 0.0)
        assertNull(smoother.add(null))
        assertEquals(220.0, smoother.add(220.0)!!, 0.0)
    }
}
