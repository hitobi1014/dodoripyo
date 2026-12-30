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

    @Test
    fun `대표 BPM은 자기 범위 안에 있다`() {
        TempoMarking.entries.forEach { marking ->
            assertEquals(marking, TempoMarking.of(marking.typicalBpm))
        }
    }

    @Test
    fun `범위는 빈틈없이 20부터 300까지 이어진다`() {
        assertEquals(20, TempoMarking.entries.first().minBpm)
        assertEquals(300, TempoMarking.entries.last().maxBpm)
        TempoMarking.entries.zipWithNext { a, b -> assertEquals(a.maxBpm + 1, b.minBpm) }
    }
}
