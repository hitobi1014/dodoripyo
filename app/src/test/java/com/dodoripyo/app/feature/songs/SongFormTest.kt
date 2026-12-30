package com.dodoripyo.app.feature.songs

import com.dodoripyo.app.domain.model.BpmBasis
import com.dodoripyo.app.domain.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongFormTest {
    private val valid = SongForm(title = "캐논", bpm = "70")

    @Test
    fun `제목과 범위 안의 BPM이 있어야 저장할 수 있다`() {
        assertTrue(valid.isValid)
        assertFalse(valid.copy(title = "  ").isValid)
        assertFalse(valid.copy(bpm = "").isValid)
        assertFalse(valid.copy(bpm = "19").isValid)
        assertFalse(valid.copy(targetBpm = "301").isValid)
        assertTrue(valid.copy(bpm = "20", targetBpm = "300").isValid)
    }

    @Test
    fun `목표 BPM을 비우면 없음이고, 8분음표 박자가 아니면 점음표 기준을 버린다`() {
        val song = valid.copy(beatUnit = 4, bpmBasis = BpmBasis.DOTTED).toSong(Song(id = "a"))

        assertNull(song.targetBpm)
        assertEquals(BpmBasis.BEAT, song.bpmBasis)
        assertEquals("a", song.id)
    }

    @Test
    fun `곡을 고쳐도 즐겨찾기는 그대로다`() {
        assertTrue(valid.toSong(Song(id = "a", favorite = true)).favorite)
    }
}
