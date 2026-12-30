package com.dodoripyo.app.feature.songs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.SongFolderRepository
import com.dodoripyo.app.data.repository.SongRepository
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.SongFolder
import com.dodoripyo.app.service.SongMetronomeLoader
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SongsViewModel @Inject constructor(
    private val songRepository: SongRepository,
    private val folderRepository: SongFolderRepository,
    instrumentRepository: InstrumentRepository,
    private val songLoader: SongMetronomeLoader
) : ViewModel() {
    private val filter = MutableStateFlow(SongFilter())
    private val effectChannel = Channel<SongsEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    val uiState: StateFlow<SongsUiState> = combine(
        songRepository.observeSongs(),
        songRepository.observeArchivedSongs(),
        instrumentRepository.observeInstruments(),
        filter
    ) { active, archived, instruments, filter ->
        val source = if (filter.showArchived) archived else active
        // 필터로 고른 악기가 보관되면 칩이 사라지므로 필터도 푼다.
        val instrumentId = filter.instrumentId?.takeIf { id -> instruments.any { it.id == id } }
        val songs = filterSongs(source, filter.query, filter.sort, instrumentId)
        SongsUiState(
            isLoading = false,
            filter = filter.copy(instrumentId = instrumentId),
            sections = sectionsOf(songs, filter.showArchived),
            instruments = instruments
        )
    }.combine(
        combine(folderRepository.observeFolders(), folderRepository.observeArchivedFolders(), ::Pair)
    ) { state, (active, archived) ->
        state.copy(folders = if (state.filter.showArchived) archived else active)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SongsUiState())

    // 검색어는 세그먼트를 옮기면 지운다.
    fun onSegmentChange(segment: LibrarySegment) =
        filter.update { it.copy(segment = segment, isSearchOpen = false, query = "") }

    // 검색창을 닫으면 검색어도 지운다.
    fun onSearchToggle() = filter.update { it.copy(isSearchOpen = !it.isSearchOpen, query = "") }

    fun onQueryChange(query: String) = filter.update { it.copy(query = query) }

    fun onSortChange(sort: SongSort) = filter.update { it.copy(sort = sort) }

    fun onInstrumentFilterChange(instrumentId: String?) = filter.update { it.copy(instrumentId = instrumentId) }

    fun onShowArchivedToggle() = filter.update { it.copy(showArchived = !it.showArchived) }

    fun onToggleFavorite(song: Song) {
        viewModelScope.launch { songRepository.setFavorite(song.id, !song.favorite) }
    }

    /** 만든 폴더를 바로 열어 곡을 담게 한다. */
    fun onCreateFolder(name: String, memo: String) {
        viewModelScope.launch {
            val id = folderRepository.save(SongFolder(name = name, memo = memo))
            effectChannel.send(SongsEffect.OpenFolder(id))
        }
    }

    /** 곡 설정을 메트로놈에 적용한 뒤 화면을 옮긴다. */
    fun onSongSelect(song: Song) {
        viewModelScope.launch {
            songLoader.load(song)
            effectChannel.send(SongsEffect.OpenMetronome)
        }
    }
}
