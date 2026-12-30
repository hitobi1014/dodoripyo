package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.TempoSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionSequencerTest {
    // 티켓 #158의 예: 1마디 100 4분, 2마디째 100 8분, 3~10마디 80 셋잇단
    private val sections = listOf(
        TempoSection(1, 100, Rhythm.QUARTER),
        TempoSection(1, 100, Rhythm.EIGHTH),
        TempoSection(8, 80, Rhythm.TRIPLET)
    )
    private val settings = MetronomeSettings(bpm = 100, beatsPerBar = 4)

    /** 박 첫머리마다의 상태. */
    private data class Beat(val frame: Long, val bar: Int, val section: Int, val bpm: Int, val isCountIn: Boolean)

    private fun BeatSequencer.beats(count: Int, plan: (beat: Int) -> SectionPlan?, loop: Boolean = true): List<Beat> {
        val beats = mutableListOf<Beat>()
        var frame = 0L
        while (beats.size < count) {
            val interval = advance(settings, sections = plan(beats.size), loopSections = loop)
            if (isFinished) break
            if (isBeatStart) beats += Beat(frame, songBar, sectionIndex, bpm, isCountIn)
            frame += interval
        }
        return beats
    }

    @Test
    fun `구간은 마디 첫 박의 샘플 위치에서 바뀐다`() {
        val plan = SectionPlan(sections)
        val beats = BeatSequencer(48_000).beats(13, { plan })

        // 100 BPM 한 박 = 28,800, 80 BPM 한 박 = 36,000
        assertEquals(Beat(0, 1, 0, 100, false), beats[0])
        assertEquals(Beat(4 * 28_800L, 2, 1, 100, false), beats[4])
        assertEquals(Beat(8 * 28_800L, 3, 2, 80, false), beats[8])
        assertEquals(Beat(8 * 28_800L + 4 * 36_000L, 4, 2, 80, false), beats[12])
    }

    @Test
    fun `구간마다 리듬대로 나눠 친다`() {
        val plan = SectionPlan(sections)
        val sequencer = BeatSequencer(48_000)
        val clicksPerBar = IntArray(4)
        repeat(4 + 8 + 12) {
            sequencer.advance(settings, sections = plan)
            clicksPerBar[sequencer.songBar]++
        }

        assertEquals(listOf(4, 8, 12), clicksPerBar.drop(1))
    }

    @Test
    fun `소수점 간격이 이어져도 오차가 쌓이지 않는다`() {
        // 44,100Hz에서 두 속도 모두 한 박이 정수로 떨어지지 않는다.
        val uneven = listOf(TempoSection(3, 97, Rhythm.TRIPLET), TempoSection(5, 131, Rhythm.SIXTEENTH))
        val plan = SectionPlan(uneven)
        val loops = 100
        val last = BeatSequencer(44_100).beats(loops * 8 * 4 + 1, { plan }).last()

        val exact = loops * (12 * 44_100 * 60.0 / 97 + 20 * 44_100 * 60.0 / 131)
        assertEquals(exact, last.frame.toDouble(), 1.0)
        assertEquals(1, last.bar)
    }

    @Test
    fun `끝나면 처음부터 반복한다`() {
        val plan = SectionPlan(sections)
        val beats = BeatSequencer(48_000).beats(41, { plan })

        assertEquals(10, beats[39].bar)
        assertEquals(0 to 1, beats[40].section to beats[40].bar)
    }

    @Test
    fun `반복을 끄면 마지막 마디 뒤에 끝난다`() {
        val plan = SectionPlan(sections)
        val sequencer = BeatSequencer(48_000)
        val beats = sequencer.beats(100, { plan }, loop = false)

        assertEquals(40, beats.size)
        assertTrue(sequencer.isFinished)
        assertEquals(null, sequencer.level)
    }

    @Test
    fun `중간 구간에서 시작하면 예비 박도 그 구간의 BPM이고 맨 처음 한 번만 친다`() {
        val plan = SectionPlan(sections, startIndex = 2)
        val beats = BeatSequencer(48_000, countInBars = 1).beats(4 + 32 + 4, { plan })

        assertEquals(List(4) { 80 }, beats.take(4).map { it.bpm })
        assertTrue(beats.take(4).all { it.isCountIn })
        assertEquals(3 to false, beats[4].bar to beats[4].isCountIn)
        // 예비 박은 구간의 마디 수에 들지 않는다.
        assertEquals(10, beats[35].bar)
        // 반복은 첫 구간으로 돌아가고 예비 박이 다시 나오지 않는다.
        assertEquals(1 to false, beats[36].bar to beats[36].isCountIn)
    }

    @Test
    fun `재생 중에 구간을 고르면 다음 마디부터 옮겨 간다`() {
        val before = SectionPlan(sections)
        val after = SectionPlan(sections, startIndex = 2)
        val beats = BeatSequencer(48_000).beats(6, { if (it < 2) before else after })

        assertEquals(listOf(0, 0, 0, 0, 2, 2), beats.map { it.section })
    }

    @Test
    fun `구간 재생을 끄면 다음 박부터 설정의 BPM과 리듬으로 친다`() {
        val plan = SectionPlan(sections, startIndex = 2)
        val sequencer = BeatSequencer(48_000)
        repeat(3) { sequencer.advance(settings, sections = plan) }

        assertEquals(28_800, sequencer.advance(settings, sections = null))
        assertEquals(BeatEventQueue.NONE, sequencer.sectionIndex)
        assertFalse(sequencer.isFinished)
    }
}
