package com.dodoripyo.app.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.RoutineRepository
import com.dodoripyo.app.data.repository.SessionRepository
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
class RoutinesViewModel @Inject constructor(
    private val repository: RoutineRepository,
    instrumentRepository: InstrumentRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {
    val uiState: StateFlow<RoutinesUiState> = combine(
        repository.observeRoutines(),
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeDefaultInstrumentId(),
        sessionRepository.observeActive()
    ) { routines, instruments, defaultId, session ->
        RoutinesUiState(false, routineSections(routines), instruments, defaultId, session != null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), RoutinesUiState())

    private val effectChannel = Channel<RoutinesEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    fun onStart(routineId: String, instrumentId: String) {
        viewModelScope.launch {
            sessionRepository.start(instrumentId, routineId)
            effectChannel.send(RoutinesEffect.OpenSession)
        }
    }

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
