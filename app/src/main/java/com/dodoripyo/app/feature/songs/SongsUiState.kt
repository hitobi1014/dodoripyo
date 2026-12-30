package com.dodoripyo.app.feature.songs

import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.Song

enum class LibrarySegment { SONGS, BOOKS, ITEMS, ROUTINES }

data class SongFilter(
    val segment: LibrarySegment = LibrarySegment.SONGS,
    val isSearchOpen: Boolean = false,
    val query: String = "",
    val sort: SongSort = SongSort.RECENT,
    val instrumentId: String? = null,
    val showArchived: Boolean = false
)

data class SongsUiState(
    val isLoading: Boolean = true,
    val filter: SongFilter = SongFilter(),
    val songs: List<Song> = emptyList(),
    val instruments: List<Instrument> = emptyList()
)

sealed interface SongsEffect {
    data object OpenMetronome : SongsEffect
}
