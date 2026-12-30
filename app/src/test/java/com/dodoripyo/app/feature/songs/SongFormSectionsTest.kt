package com.dodoripyo.app.feature.songs

import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.TempoSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongFormSectionsTest {
    private val form = SongForm(title = "캐논", bpm = "100", rhythm = Rhythm.EIGHTH)

    @Test
    fun `켜면 지금 설정으로 구간 하나가 생기고 추가하면 앞 구간을 복사한다`() {
        val on = form.withSectionsOn(true).withSectionAdded()

        assertEquals(List(2) { TempoSection(4, 100, Rhythm.EIGHTH) }, on.sections.map { it.section })
        assertEquals(2, on.sections.map { it.id }.toSet().size)
    }

    @Test
    fun `복제는 바로 뒤에 들어가고 순서를 바꾸면 대표 BPM도 따라간다`() {
        val base = SongForm.from(
            Song(
                title = "캐논",
                sections = listOf(TempoSection(1, 90, Rhythm.QUARTER), TempoSection(2, 120, Rhythm.EIGHTH))
            )
        )
        val duplicated = base.withSectionDuplicated(base.sections.first().id)
        assertEquals(listOf(90, 90, 120), duplicated.sections.map { it.section.bpm })

        val song = duplicated.withSectionOrder(duplicated.sections.map { it.id }.reversed()).toSong(Song())

        assertEquals(listOf(120, 90, 90), song.sections.map { it.bpm })
        assertEquals(120 to Rhythm.EIGHTH, song.bpm to song.rhythm)
    }

    @Test
    fun `끄고 저장하면 구간이 없고 다시 켜면 편집하던 구간이 남아 있다`() {
        val off = form.withSectionsOn(true).withSectionAdded().withSectionsOn(false)

        assertTrue(off.toSong(Song()).sections.isEmpty())
        assertEquals(2, off.withSectionsOn(true).sections.size)
    }

    @Test
    fun `마지막 구간을 지우면 꺼진다`() {
        val on = form.withSectionsOn(true)

        assertFalse(on.withSectionRemoved(on.sections.single().id).isSectionsOn)
    }
}
