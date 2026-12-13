package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.BpmBasis
import com.dodoripyo.app.domain.model.MetronomeSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class BeatSequencerTest {
    private val settings = MetronomeSettings(bpm = 120, beatsPerBar = 3)

    private fun BeatSequencer.take(count: Int, latest: MetronomeSettings) = List(count) {
        advance(latest)
        beatIndex to level
    }

    @Test
    fun `첫 박은 강세, 나머지는 보통이고 마디가 돌아온다`() {
        val expected = listOf(
            0 to ClickLevel.ACCENT,
            1 to ClickLevel.BEAT,
            2 to ClickLevel.BEAT,
            0 to ClickLevel.ACCENT
        )

        assertEquals(expected, BeatSequencer(48_000).take(4, settings))
    }

    @Test
    fun `첫 박 강세를 끄면 모두 보통 박이다`() {
        val levels = BeatSequencer(48_000).take(4, settings.copy(accentFirst = false)).map { it.second }

        assertEquals(List(4) { ClickLevel.BEAT }, levels)
    }

    @Test
    fun `세분박은 박 사이를 같은 간격으로 나눈다`() {
        val sequencer = BeatSequencer(48_000)
        val triplet = settings.copy(subdivision = 3)

        val intervals = List(3) { sequencer.advance(triplet) }

        assertEquals(listOf(8_000, 8_000, 8_000), intervals)
        assertEquals(ClickLevel.SUBDIVISION, sequencer.level)
    }

    @Test
    fun `BPM과 세분박 변경은 다음 박부터 적용된다`() {
        val sequencer = BeatSequencer(48_000)
        val before = settings.copy(subdivision = 2)
        val after = settings.copy(bpm = 60, subdivision = 1)

        assertEquals(12_000, sequencer.advance(before))
        assertEquals(12_000, sequencer.advance(after)) // 같은 박의 남은 세분박
        assertEquals(48_000, sequencer.advance(after)) // 다음 박
        assertEquals(1, sequencer.beatIndex)
    }

    @Test
    fun `박자를 줄여 현재 박이 마디를 넘으면 첫 박으로 돌아간다`() {
        val sequencer = BeatSequencer(48_000)
        sequencer.take(4, settings.copy(beatsPerBar = 6))

        sequencer.advance(settings.copy(beatsPerBar = 2))

        assertEquals(0, sequencer.beatIndex)
    }

    @Test
    fun `점4분음표 기준 6-8박자는 8분음표를 BPM의 3배로 친다`() {
        val dotted = settings.copy(bpm = 60, beatsPerBar = 6, beatUnit = 8, bpmBasis = BpmBasis.DOTTED)

        assertEquals(16_000, BeatSequencer(48_000).advance(dotted))
        assertEquals(48_000, BeatSequencer(48_000).advance(dotted.copy(bpmBasis = BpmBasis.BEAT)))
    }
}
