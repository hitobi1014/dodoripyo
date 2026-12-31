package com.dodoripyo.app.feature.songs

import androidx.compose.foundation.layout.size
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.SongFolder
import com.dodoripyo.app.domain.model.SongSection

enum class LibrarySegment(val isSearchable: Boolean) {
    SONGS(isSearchable = true),
    BOOKS(isSearchable = false),
    ITEMS(isSearchable = true),
    ROUTINES(isSearchable = false)
}

data class SongFilter(
    val segment: LibrarySegment = LibrarySegment.SONGS,
    /** 곡과 연습 항목 세그먼트가 함께 쓴다. */
    val query: String = "",
    val sort: SongSort = SongSort.RECENT,
    val instrumentId: String? = null,
    val showArchived: Boolean = false
)

data class SongsUiState(
    val isLoading: Boolean = true,
    val filter: SongFilter = SongFilter(),
    /** 즐겨찾기와 나머지. 보관함은 나누지 않는다. */
    val sections: List<SongSection> = emptyList(),
    /** 보관함을 보는 중이면 보관한 폴더다. */
    val folders: List<SongFolder> = emptyList(),
    val instruments: List<Instrument> = emptyList()
) {
    val songCount: Int get() = sections.sumOf { it.songs.size }

    /** 곡마다 담긴 폴더 이름. */
    val folderNames: Map<String, List<String>> =
        folders.flatMap { folder -> folder.songs.map { it.id to folder.name } }.groupBy({ it.first }, { it.second })
}

sealed interface SongsEffect {
    data object OpenMetronome : SongsEffect

    data class OpenFolder(val folderId: String) : SongsEffect
}
