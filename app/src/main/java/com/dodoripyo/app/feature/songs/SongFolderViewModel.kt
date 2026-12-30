package com.dodoripyo.app.feature.songs

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.SongFolderRepository
import com.dodoripyo.app.data.repository.SongRepository
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.SongFolder
import com.dodoripyo.app.service.SongMetronomeLoader
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SongFolderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SongFolderRepository,
    songRepository: SongRepository,
    private val songLoader: SongMetronomeLoader
) : ViewModel() {
    // 라우트 인자 이름과 같다.
    private val folderId: String = checkNotNull(savedStateHandle["folderId"])

    private val effectChannel = Channel<SongFolderEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    val uiState: StateFlow<SongFolderUiState> = combine(
        repository.observeFolder(folderId),
        songRepository.observeSongs()
    ) { folder, songs ->
        val addedIds = folder?.songs.orEmpty().map { it.id }.toSet()
        // 곡 목록의 기본 정렬처럼 최근에 고친 곡이 위에 온다.
        SongFolderUiState(false, folder, songs.filterNot { it.id in addedIds }.sortedByDescending { it.updatedAt })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SongFolderUiState())

    /** 곡 설정을 메트로놈에 적용한 뒤 화면을 옮긴다. */
    fun onSongSelect(song: Song) {
        viewModelScope.launch {
            songLoader.load(song)
            effectChannel.send(SongFolderEffect.OpenMetronome)
        }
    }

    fun onAddSongs(songIds: List<String>) {
        viewModelScope.launch { repository.addSongs(folderId, songIds) }
    }

    fun onRemoveSong(songId: String) {
        viewModelScope.launch { repository.removeSong(folderId, songId) }
    }

    fun onReorder(songIds: List<String>) {
        viewModelScope.launch { repository.reorder(folderId, songIds) }
    }

    fun onEdit(name: String, memo: String) {
        viewModelScope.launch { repository.save(SongFolder(folderId, name, memo)) }
    }

    fun onArchive() {
        viewModelScope.launch {
            repository.archive(folderId)
            effectChannel.send(SongFolderEffect.Close)
        }
    }

    fun onUnarchive() {
        viewModelScope.launch { repository.unarchive(folderId) }
    }
}
