package com.dodoripyo.app.feature.songs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.SongRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@HiltViewModel
class SongsViewModel @Inject constructor(songRepository: SongRepository, instrumentRepository: InstrumentRepository) :
    ViewModel() {
    private val filter = MutableStateFlow(SongFilter())

    val uiState: StateFlow<SongsUiState> = combine(
        songRepository.observeSongs(),
        songRepository.observeArchivedSongs(),
        instrumentRepository.observeInstruments(),
        filter
    ) { active, archived, instruments, filter ->
        val source = if (filter.showArchived) archived else active
        SongsUiState(
            isLoading = false,
            filter = filter,
            songs = filterSongs(source, filter.query, filter.sort, filter.instrumentId),
            instruments = instruments
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SongsUiState())

    fun onSegmentChange(segment: LibrarySegment) = filter.update { it.copy(segment = segment) }

    // 검색창을 닫으면 검색어도 지운다.
    fun onSearchToggle() = filter.update { it.copy(isSearchOpen = !it.isSearchOpen, query = "") }

    fun onQueryChange(query: String) = filter.update { it.copy(query = query) }

    fun onSortChange(sort: SongSort) = filter.update { it.copy(sort = sort) }

    fun onInstrumentFilterChange(instrumentId: String?) = filter.update { it.copy(instrumentId = instrumentId) }

    fun onShowArchivedToggle() = filter.update { it.copy(showArchived = !it.showArchived) }

    // 곡 설정을 메트로놈에 적용하는 연결은 M2-5에서 한다.
    fun onPlaySong() = Unit
}
