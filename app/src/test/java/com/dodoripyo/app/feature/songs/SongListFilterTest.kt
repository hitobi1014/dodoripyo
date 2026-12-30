package com.dodoripyo.app.feature.songs

import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.SongSection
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
    fun `즐겨찾기를 위로 묶고 묶음 안에서는 정렬을 따른다`() {
        val starred = songs.map { it.copy(favorite = it.id != "b") }

        val sections = sectionsOf(filterSongs(starred, "", SongSort.TITLE, null), isArchive = false)

        assertEquals(listOf(true to listOf("c", "a"), false to listOf("b")), sections.map(::summary))
    }

    @Test
    fun `결과가 없는 묶음은 뺀다`() {
        assertEquals(listOf(false to listOf("a", "b", "c")), sectionsOf(songs, isArchive = false).map(::summary))
        val starred = songs.map { it.copy(favorite = true) }
        assertEquals(listOf(true to listOf("a", "b", "c")), sectionsOf(starred, isArchive = false).map(::summary))
        assertEquals(emptyList<SongSection>(), sectionsOf(emptyList(), isArchive = false))
    }

    @Test
    fun `보관함은 즐겨찾기를 나누지 않는다`() {
        val archived = songs.map { it.copy(favorite = it.id == "b", archivedAt = 1) }

        assertEquals(listOf(false to listOf("a", "b", "c")), sectionsOf(archived, isArchive = true).map(::summary))
        assertEquals(emptyList<SongSection>(), sectionsOf(emptyList(), isArchive = true))
    }

    private fun summary(section: SongSection) = section.isFavorite to section.songs.map { it.id }

    @Test
    fun `악기로 거르고 검색과 함께 쓴다`() {
        assertEquals(listOf("b", "a"), ids(instrumentId = "piano"))
        assertEquals(listOf("a"), ids(query = "캐논", instrumentId = "piano"))
        assertEquals(emptyList<String>(), ids(query = "캐논", instrumentId = "guitar"))
    }
}
