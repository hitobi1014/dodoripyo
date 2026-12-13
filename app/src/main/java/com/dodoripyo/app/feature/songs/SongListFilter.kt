package com.dodoripyo.app.feature.songs

import com.dodoripyo.app.domain.model.Song

enum class SongSort { RECENT, TITLE }

/** 제목·작곡가 검색, 악기 필터, 정렬을 적용한다. */
fun filterSongs(songs: List<Song>, query: String, sort: SongSort, instrumentId: String?): List<Song> {
    val keyword = query.trim()
    val filtered = songs.filter { song ->
        val matchesQuery = keyword.isEmpty() ||
            song.title.contains(keyword, ignoreCase = true) ||
            song.composer?.contains(keyword, ignoreCase = true) == true
        matchesQuery && (instrumentId == null || song.instrumentId == instrumentId)
    }
    return when (sort) {
        SongSort.RECENT -> filtered.sortedByDescending { it.updatedAt }
        SongSort.TITLE -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }
}
