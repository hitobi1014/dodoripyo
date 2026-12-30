package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.Polyrhythm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PolyrhythmSequencerTest {
    private class Hits {
        val upper = mutableListOf<Long>()
        val lower = mutableListOf<Long>()
        val starts = mutableListOf<Long>()
    }

    private fun PolyrhythmSequencer.play(cycles: Int, rhythm: (cycle: Int) -> Polyrhythm): Hits {
        val hits = Hits()
        var frame = 0L
        while (true) {
            val interval = advance(rhythm(hits.starts.size))
            if (isCycleStart) hits.starts += frame
            if (hits.starts.size > cycles) return hits
            if (upperHit != PolyrhythmSequencer.NONE) hits.upper += frame
            if (lowerHit != PolyrhythmSequencer.NONE) hits.lower += frame
            frame += interval
        }
    }

    private fun assertNear(expected: List<Double>, actual: List<Long>) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (e, a) -> assertEquals(e, a.toDouble(), 1.0) }
    }

    private fun ratio(upper: Int, lower: Int, bpm: Int = 60) = Polyrhythm(bpm = bpm).withCounts(upper, lower)

    @Test
    fun `BPM은 아랫줄 기준이다`() {
        val hits = PolyrhythmSequencer(48_000).play(1) { ratio(3, 2) }

        assertEquals(listOf(0L, 48_000L), hits.lower)
        assertEquals(listOf(0L, 32_000L, 64_000L), hits.upper)
    }

    @Test
    fun `두 줄은 한 바퀴를 각각 똑같이 나눈다`() {
        listOf(4 to 3, 7 to 5, 2 to 3, 9 to 8, 1 to 1, 4 to 2).forEach { (upper, lower) ->
            val hits = PolyrhythmSequencer(44_100).play(1) { ratio(upper, lower, bpm = 97) }
            val cycle = 44_100 * 60.0 / 97 * lower

            assertNear(List(upper) { it * cycle / upper }, hits.upper)
            assertNear(List(lower) { it * cycle / lower }, hits.lower)
        }
    }

    @Test
    fun `10분 동안 쳐도 첫 박은 늘 함께 나고 밀리지 않는다`() {
        val cycle = 44_100 * 60.0 / 97 * 5
        val cycles = (600 * 44_100 / cycle).toInt()
        val hits = PolyrhythmSequencer(44_100).play(cycles) { ratio(7, 5, bpm = 97) }

        // 한 바퀴의 첫 소리는 두 줄이 정확히 같은 샘플에서 난다.
        assertEquals(hits.starts.dropLast(1), hits.upper.chunked(7).map { it.first() })
        assertEquals(hits.starts.dropLast(1), hits.lower.chunked(5).map { it.first() })
        assertEquals(cycles * cycle, hits.starts.last().toDouble(), 1.0)
    }

    @Test
    fun `횟수를 바꾸면 다음 바퀴부터 적용된다`() {
        val hits = PolyrhythmSequencer(48_000).play(2) { cycle -> if (cycle == 0) ratio(3, 2) else ratio(4, 3) }

        assertEquals(3 + 4, hits.upper.size)
        assertEquals(2 + 3, hits.lower.size)
        assertEquals(96_000L, hits.starts[1])
    }

    @Test
    fun `예비 박은 아랫줄 박으로만 친다`() {
        val sequencer = PolyrhythmSequencer(48_000, countInBars = 1)
        val countIn = List(2) {
            sequencer.advance(ratio(3, 2)).also { assertTrue(sequencer.isCountIn) } to
                (sequencer.upperHit to sequencer.lowerHit)
        }

        assertEquals(
            listOf(48_000 to (PolyrhythmSequencer.NONE to 0), 48_000 to (PolyrhythmSequencer.NONE to 1)),
            countIn
        )
        assertEquals(32_000, sequencer.advance(ratio(3, 2)))
        assertEquals(0 to 0, sequencer.upperHit to sequencer.lowerHit)
        assertTrue(!sequencer.isCountIn)
    }
}
