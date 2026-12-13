package com.dodoripyo.app.feature.metronome

import org.junit.Assert.assertEquals
import org.junit.Test

class TempoMarkingTest {
    @Test
    fun `경계값의 빠르기말`() {
        assertEquals(TempoMarking.LARGO, TempoMarking.of(20))
        assertEquals(TempoMarking.ANDANTE, TempoMarking.of(107))
        assertEquals(TempoMarking.MODERATO, TempoMarking.of(108))
        assertEquals(TempoMarking.ALLEGRO, TempoMarking.of(120))
        assertEquals(TempoMarking.PRESTISSIMO, TempoMarking.of(300))
    }
}
