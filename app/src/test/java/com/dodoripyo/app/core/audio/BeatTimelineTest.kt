package com.dodoripyo.app.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BeatTimelineTest {
    @Test
    fun `나누어떨어지는 BPM은 매 박 같은 간격이다`() {
        val timeline = BeatTimeline(48_000)
        repeat(10) { assertEquals(24_000, timeline.nextIntervalSamples(120)) }
    }

    @Test
    fun `세분박은 간격을 나눈다`() {
        val timeline = BeatTimeline(48_000)
        assertEquals(8_000, timeline.nextIntervalSamples(120, subdivision = 3))
    }

    @Test
    fun `나누어떨어지지 않는 BPM도 10분 누적 오차가 1샘플 미만이다`() {
        for (sampleRate in listOf(44_100, 48_000)) {
            for (bpm in listOf(77, 113, 121, 199)) {
                val timeline = BeatTimeline(sampleRate)
                val beats = bpm * 10 // 10분
                var total = 0L
                repeat(beats) { total += timeline.nextIntervalSamples(bpm) }
                val exact = beats * sampleRate * 60.0 / bpm
                assertTrue("sr=$sampleRate bpm=$bpm 오차=${exact - total}", exact - total in 0.0..1.0)
            }
        }
    }

    @Test
    fun `reset하면 소수점 누적이 사라진다`() {
        val timeline = BeatTimeline(44_100)
        val first = timeline.nextIntervalSamples(113)
        timeline.nextIntervalSamples(113)
        timeline.reset()
        assertEquals(first, timeline.nextIntervalSamples(113))
    }
}
