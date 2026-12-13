package com.dodoripyo.app.feature.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.RoutineRepository
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.domain.model.Routine
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LogViewModel @Inject constructor(
    instrumentRepository: InstrumentRepository,
    routineRepository: RoutineRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {
    private val pickedId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LogUiState> = combine(
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeDefaultInstrumentId(),
        routineRepository.observeRoutines(),
        sessionRepository.observeActive(),
        pickedId
    ) { instruments, defaultId, routines, session, picked ->
        LogUiState(false, instruments, picked, defaultId, routines, session != null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), LogUiState())

    private val effectChannel = Channel<LogEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    fun onPickInstrument(id: String) {
        pickedId.value = id
    }

    fun onStartFree() = start(uiState.value.selectedId, null)

    fun onStartRoutine(routine: Routine) = start(uiState.value.instrumentFor(routine), routine.id)

    private fun start(instrumentId: String?, routineId: String?) {
        if (instrumentId == null) return
        viewModelScope.launch {
            sessionRepository.start(instrumentId, routineId)
            effectChannel.send(LogEffect.OpenSession)
        }
    }
}
