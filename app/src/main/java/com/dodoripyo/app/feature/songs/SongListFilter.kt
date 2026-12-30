package com.dodoripyo.app.feature.songs

import com.dodoripyo.app.core.common.matchesSearch
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.SongSection
import com.dodoripyo.app.domain.model.songSections

enum class SongSort { RECENT, TITLE }

/** 제목·작곡가 검색, 악기 필터, 정렬을 적용한다. */
fun filterSongs(songs: List<Song>, query: String, sort: SongSort, instrumentId: String?): List<Song> {
    val filtered = songs.filter { song ->
        val matchesQuery = song.title.matchesSearch(query) || song.composer?.matchesSearch(query) == true
        matchesQuery && (instrumentId == null || song.instrumentId == instrumentId)
    }
    return when (sort) {
        SongSort.RECENT -> filtered.sortedByDescending { it.updatedAt }
        SongSort.TITLE -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }
}

/** 보관함에서는 별을 보여 주지 않으므로 한 묶음으로 둔다. */
fun sectionsOf(songs: List<Song>, isArchive: Boolean): List<SongSection> = when {
    !isArchive -> songSections(songs)
    songs.isEmpty() -> emptyList()
    else -> listOf(SongSection(isFavorite = false, songs = songs))
}
