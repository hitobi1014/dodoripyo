package com.dodoripyo.app.feature.songs

import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.SongFolder

/** 다 읽었는데 [folder]가 없으면 지워진 폴더다. */
data class SongFolderUiState(
    val isLoading: Boolean = true,
    val folder: SongFolder? = null,
    /** 아직 이 폴더에 없는 곡. */
    val pickerSongs: List<Song> = emptyList()
)

sealed interface SongFolderEffect {
    data object OpenMetronome : SongFolderEffect

    data object Close : SongFolderEffect
}
