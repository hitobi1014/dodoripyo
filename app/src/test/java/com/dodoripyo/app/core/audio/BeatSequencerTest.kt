package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.BeatAccent
import com.dodoripyo.app.domain.model.BpmBasis
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.TempoTrainer
import com.dodoripyo.app.domain.model.legacyAccents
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
        val levels = BeatSequencer(48_000).take(4, settings.copy(accents = legacyAccents(3, false))).map { it.second }

        assertEquals(List(4) { ClickLevel.BEAT }, levels)
    }

    @Test
    fun `세분박은 박 사이를 같은 간격으로 나눈다`() {
        val sequencer = BeatSequencer(48_000)
        val triplet = settings.copy(rhythm = Rhythm.TRIPLET)

        val intervals = List(3) { sequencer.advance(triplet) }

        assertEquals(listOf(8_000, 8_000, 8_000), intervals)
        assertEquals(ClickLevel.SUBDIVISION, sequencer.level)
    }

    @Test
    fun `BPM과 세분박 변경은 다음 박부터 적용된다`() {
        val sequencer = BeatSequencer(48_000)
        val before = settings.copy(rhythm = Rhythm.EIGHTH)
        val after = settings.copy(bpm = 60, rhythm = Rhythm.QUARTER)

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

    private fun levels(latest: MetronomeSettings, count: Int): List<ClickLevel?> {
        val sequencer = BeatSequencer(48_000)
        return List(count) {
            sequencer.advance(latest)
            sequencer.level
        }
    }

    @Test
    fun `셔플은 셋 중 가운데 칸을 쉰다`() {
        val expected = listOf(ClickLevel.ACCENT, null, ClickLevel.SUBDIVISION, ClickLevel.BEAT)

        assertEquals(expected, levels(settings.copy(rhythm = Rhythm.SHUFFLE), 4))
    }

    @Test
    fun `뒷박만이면 뒷박이 박의 세기로 울린다`() {
        val expected = listOf(null, ClickLevel.ACCENT, null, ClickLevel.BEAT)

        assertEquals(expected, levels(settings.copy(rhythm = Rhythm.OFFBEAT), 4))
    }

    @Test
    fun `소리 없는 박은 나눠 치는 칸까지 조용하다`() {
        val muted = settings.copy(
            beatsPerBar = 2,
            rhythm = Rhythm.EIGHTH,
            accents = listOf(BeatAccent.MUTE, BeatAccent.ACCENT)
        )

        assertEquals(listOf(null, null, ClickLevel.ACCENT, ClickLevel.SUBDIVISION), levels(muted, 4))
    }

    @Test
    fun `쉬는 칸이 있어도 간격은 같다`() {
        val sequencer = BeatSequencer(48_000)
        val shuffle = settings.copy(rhythm = Rhythm.SHUFFLE)

        assertEquals(List(6) { 8_000 }, List(6) { sequencer.advance(shuffle) })
    }

    @Test
    fun `6_8은 셋씩 묶은 첫 박이 강세다`() {
        val sixEight = settings.copy(beatsPerBar = 6, beatUnit = 8)
        val strong = levels(sixEight, 6).map { it == ClickLevel.ACCENT }

        assertEquals(listOf(true, false, false, true, false, false), strong)
    }

    @Test
    fun `예비 박은 리듬과 무음 없이 박만 치고 끝나면 설정대로 친다`() {
        val latest = settings.copy(
            beatsPerBar = 2,
            rhythm = Rhythm.EIGHTH,
            accents = listOf(BeatAccent.MUTE, BeatAccent.NORMAL)
        )
        val sequencer = BeatSequencer(48_000, countInBars = 1)

        val clicks = List(6) {
            val interval = sequencer.advance(latest)
            Triple(interval, sequencer.level, sequencer.isCountIn)
        }

        assertEquals(
            listOf(
                Triple(24_000, ClickLevel.ACCENT, true),
                Triple(24_000, ClickLevel.BEAT, true),
                Triple(12_000, null, false),
                Triple(12_000, null, false),
                Triple(12_000, ClickLevel.BEAT, false),
                Triple(12_000, ClickLevel.SUBDIVISION, false)
            ),
            clicks
        )
    }

    @Test
    fun `템포 올리기는 정한 마디마다 마디 첫 박에서 올리고 목표에서 멈춘다`() {
        val trainer = TempoTrainer(isOn = true, startBpm = 60, targetBpm = 70, step = 6, everyBars = 2)
        val sequencer = BeatSequencer(48_000, countInBars = 1, trainer = trainer)
        val latest = settings.copy(beatsPerBar = 1)

        val bpms = List(8) {
            sequencer.advance(latest)
            sequencer.bpm
        }

        // 첫 마디는 예비 박이라 세지 않는다.
        assertEquals(listOf(60, 60, 60, 66, 66, 70, 70, 70), bpms)
    }

    @Test
    fun `템포 올리기를 멈추면 다음 박부터 설정의 BPM을 따른다`() {
        val trainer = TempoTrainer(isOn = true, startBpm = 60)
        val sequencer = BeatSequencer(48_000, trainer = trainer)

        assertEquals(48_000, sequencer.advance(settings))
        assertEquals(24_000, sequencer.advance(settings, useTrainer = false))
    }
}
