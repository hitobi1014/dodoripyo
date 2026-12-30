package com.dodoripyo.app.feature.songs

import com.dodoripyo.app.domain.model.Song
import org.junit.Assert.assertEquals
import org.junit.Test

class SongListFilterTest {
    private val songs = listOf(
        Song(id = "a", title = "캐논", composer = "파헬벨", updatedAt = 1, instrumentId = "piano"),
        Song(id = "b", title = "녹턴", composer = "Chopin", updatedAt = 3, instrumentId = "piano"),
        Song(id = "c", title = "고향의 봄", composer = null, updatedAt = 2, instrumentId = "guitar")
    )

    private fun ids(query: String = "", sort: SongSort = SongSort.RECENT, instrumentId: String? = null) =
        filterSongs(songs, query, sort, instrumentId).map { it.id }

    @Test
    fun `최근 수정 순`() {
        assertEquals(listOf("b", "c", "a"), ids())
    }

    @Test
    fun `제목 순`() {
        assertEquals(listOf("c", "b", "a"), ids(sort = SongSort.TITLE))
    }

    @Test
    fun `제목이나 작곡가로 대소문자 없이 검색한다`() {
        assertEquals(listOf("c"), ids(query = " 고향 "))
        assertEquals(listOf("b"), ids(query = "chopin"))
        assertEquals(emptyList<String>(), ids(query = "없는 곡"))
    }

    @Test
    fun `제목과 작곡가를 초성으로도 찾는다`() {
        assertEquals(listOf("c"), ids(query = "ㄱㅎㅇㅂ"))
        assertEquals(listOf("a"), ids(query = "ㅍㅎ벨"))
    }

    @Test
    fun `악기로 거르고 검색과 함께 쓴다`() {
        assertEquals(listOf("b", "a"), ids(instrumentId = "piano"))
        assertEquals(listOf("a"), ids(query = "캐논", instrumentId = "piano"))
        assertEquals(emptyList<String>(), ids(query = "캐논", instrumentId = "guitar"))
    }
}
