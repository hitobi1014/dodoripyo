package com.dodoripyo.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TempoSectionTest {
    private val sections = listOf(TempoSection(2, 100, Rhythm.EIGHTH), TempoSection(8, 80, Rhythm.TRIPLET))

    @Test
    fun `저장한 구간을 다시 읽는다`() {
        assertEquals(sections, decodeSections(encodeSections(sections)))
        assertEquals(null, encodeSections(emptyList()))
    }

    @Test
    fun `비었거나 깨진 값은 구간이 없는 것으로 읽고 범위를 맞춘다`() {
        assertEquals(emptyList<TempoSection>(), decodeSections(null))
        assertEquals(emptyList<TempoSection>(), decodeSections("[{"))
        assertEquals(
            listOf(TempoSection(999, 20, Rhythm.QUARTER)),
            decodeSections("""[{"bars":5000,"bpm":1,"rhythm":"UNKNOWN","later":1}]""")
        )
    }

    @Test
    fun `시작 마디는 앞 구간의 마디 수로 정한다`() {
        assertEquals(listOf(1, 3), listOf(sections.startBar(0), sections.startBar(1)))
    }

    @Test
    fun `구간이 있는 곡에 메트로놈 설정을 저장해도 BPM과 리듬은 1구간 값이다`() {
        val song = Song(title = "캐논").withSections(sections)

        val saved = song.withMetronome(MetronomeSettings(bpm = 200, beatsPerBar = 3, sound = ClickSound.WOOD))

        assertEquals(100 to Rhythm.EIGHTH, saved.bpm to saved.rhythm)
        assertEquals(sections, saved.sections)
        assertEquals(3 to ClickSound.WOOD, saved.beatsPerBar to saved.sound)
    }
}
