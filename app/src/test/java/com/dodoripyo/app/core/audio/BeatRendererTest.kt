package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.BeatAccent
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.TempoSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BeatRendererTest {
    private val live = LiveMetronome().apply { settings = MetronomeSettings(bpm = 120, beatsPerBar = 2) }
    private val events = BeatEventQueue()
    private val clicks = BeatEventQueue()
    private val renderer = BeatRenderer(BeatSequencer(48_000), live, ClickClips(48_000), events, clicks)

    private fun render(frames: Int) = ShortArray(frames).also { renderer.render(it) }

    @Test
    fun `정해진 샘플 위치에서 클릭이 시작된다`() {
        val buffer = render(48_000)

        // 클릭의 첫 샘플은 0이라 다음 샘플로 본다.
        assertTrue(buffer[1] != 0.toShort())
        assertTrue(buffer.slice(23_000..24_000).all { it == 0.toShort() })
        assertTrue(buffer[24_001] != 0.toShort())
    }

    @Test
    fun `반복 없는 구간이 끝나면 무음만 채운다`() {
        live.sections = SectionPlan(listOf(TempoSection(1, 120, Rhythm.QUARTER)))
        live.loopSections = false

        render(47_999)
        assertFalse(renderer.isFinished)
        val after = render(24_000)

        assertTrue(renderer.isFinished)
        assertTrue(after.all { it == 0.toShort() })
        assertEquals(1, events.beatAt(100_000))
        assertEquals(1, events.audibleSongBar)
    }

    @Test
    fun `소리가 난 때마다 클릭으로 남기고 소리 없는 박은 남기지 않는다`() {
        live.settings = live.settings.copy(rhythm = Rhythm.EIGHTH)
        render(48_000)
        events.beatAt(47_999)
        clicks.beatAt(47_999)
        assertEquals(2, events.audibleCount)
        assertEquals(4, clicks.audibleCount)

        live.settings = live.settings.copy(rhythm = Rhythm.QUARTER, accents = List(2) { BeatAccent.MUTE })
        render(48_000)
        events.beatAt(95_999)
        clicks.beatAt(95_999)
        assertEquals(4, events.audibleCount)
        assertEquals(4, clicks.audibleCount)
    }
}
