package com.dodoripyo.app.feature.tuner

import org.junit.Assert.assertEquals
import org.junit.Test

class TuningTest {
    @Test
    fun `10센트 안이면 맞은 것이다`() {
        for (cents in listOf(-10.0, -10.4, 0.0, 10.4)) assertEquals(Tuning.IN_TUNE, tuningOf(cents))
    }

    @Test
    fun `10센트를 넘으면 낮거나 높다`() {
        assertEquals(Tuning.LOW, tuningOf(-10.6))
        assertEquals(Tuning.HIGH, tuningOf(10.6))
    }
}
