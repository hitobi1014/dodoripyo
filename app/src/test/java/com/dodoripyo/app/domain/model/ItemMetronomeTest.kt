package com.dodoripyo.app.domain.model

import com.dodoripyo.app.domain.model.Rhythm
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemMetronomeTest {
    private val current = MetronomeSettings(bpm = 200, volume = 0.5f, rhythm = Rhythm.SIXTEENTH)
    private val song = Song(id = "s", bpm = 90, beatsPerBar = 3, sound = ClickSound.WOOD)
    private val last = SavedMetronome(100, 6, 2, ClickSound.COWBELL)

    private fun resolve(inSession: SavedMetronome? = null, last: SavedMetronome? = null, song: Song? = null) =
        itemMetronomeSettings(current, MetronomeSource(song?.id, inSession, last), song, ClickSound.ELECTRONIC)

    @Test
    fun `남긴 값이 없으면 앱 기본값이고 음량은 유지한다`() {
        assertEquals(MetronomeSettings(volume = 0.5f, sound = ClickSound.ELECTRONIC), resolve())
    }

    @Test
    fun `일반 항목은 마지막 값을 쓴다`() {
        val settings = resolve(last = last)

        assertEquals(listOf(100, 6, 2), listOf(settings.bpm, settings.beatsPerBar, settings.subdivision))
        assertEquals(ClickSound.COWBELL, settings.sound)
    }

    @Test
    fun `곡 항목은 마지막 값보다 곡 설정이 앞선다`() {
        val settings = resolve(last = last, song = song)

        assertEquals(90, settings.bpm)
        assertEquals(3, settings.beatsPerBar)
        assertEquals(ClickSound.WOOD, settings.sound)
    }

    @Test
    fun `이번 세션에서 쓰던 값이 가장 앞선다`() {
        val settings = resolve(inSession = SavedMetronome(110, 4, 1), last = last, song = song)

        assertEquals(110, settings.bpm)
        assertEquals(ClickSound.COWBELL, settings.sound)
    }
}
