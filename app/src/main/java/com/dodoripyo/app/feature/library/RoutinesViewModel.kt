package com.dodoripyo.app.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.RoutineRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RoutinesViewModel @Inject constructor(
    private val repository: RoutineRepository,
    instrumentRepository: InstrumentRepository
) : ViewModel() {
    val uiState: StateFlow<RoutinesUiState> = combine(
        repository.observeRoutines(),
        instrumentRepository.observeInstruments()
    ) { routines, instruments ->
        RoutinesUiState(false, routineSections(routines), instruments.associate { it.id to it.name })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), RoutinesUiState())

    fun onToggleFavorite(id: String, favorite: Boolean) {
        viewModelScope.launch { repository.setFavorite(id, favorite) }
    }

    fun onDuplicate(id: String, name: String) {
        viewModelScope.launch { repository.duplicate(id, name) }
    }

    fun onArchive(id: String) {
        viewModelScope.launch { repository.archive(id) }
    }
}
