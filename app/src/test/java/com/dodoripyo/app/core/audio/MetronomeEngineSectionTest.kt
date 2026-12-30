package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.TempoSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 재생하지 않을 때의 구간 상태. */
class MetronomeEngineSectionTest {
    private val engine = MetronomeEngine()
    private val sections = listOf(TempoSection(2, 100, Rhythm.EIGHTH), TempoSection(4, 160, Rhythm.QUARTER))

    @Test
    fun `구간을 올려도 설정의 BPM은 1구간 값이다`() {
        engine.updateSettings { MetronomeSettings(bpm = 60) }

        engine.setSections(sections)
        engine.startFromSection(1)

        val state = engine.state.value
        assertTrue(state.sections.isActive)
        assertEquals(160, state.sections.current?.bpm)
        assertEquals(3, state.sections.currentBar)
        assertEquals(100 to Rhythm.EIGHTH, state.settings.bpm to state.settings.rhythm)
    }

    @Test
    fun `껐다가 다시 켜면 대표 BPM이 1구간으로 돌아온다`() {
        engine.setSections(sections)
        engine.setSectionsOn(false)
        engine.updateSettings { it.copy(bpm = 72) }
        assertFalse(engine.state.value.sections.isActive)
        assertEquals(72, engine.state.value.settings.bpm)

        engine.setSectionsOn(true)

        assertEquals(100, engine.state.value.settings.bpm)
    }

    @Test
    fun `구간이 없는 곡은 켜지지 않고 BPM도 그대로다`() {
        engine.updateSettings { it.copy(bpm = 72) }

        engine.setSections(emptyList())
        engine.setSectionsOn(true)
        engine.startFromSection(3)

        assertFalse(engine.state.value.sections.isActive)
        assertEquals(72, engine.state.value.settings.bpm)
    }

    @Test
    fun `구간을 고르고 반복을 꺼도 고른 구간에서 시작한다`() {
        engine.setSections(sections)
        engine.startFromSection(1)

        engine.setSectionLoop(false)

        val playback = engine.state.value.sections
        assertEquals(1, playback.currentIndex)
        assertEquals(1, playback.barInSection)
        assertFalse(playback.isLoop)
    }
}
