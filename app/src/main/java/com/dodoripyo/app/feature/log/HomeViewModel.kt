package com.dodoripyo.app.feature.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.HistoryRepository
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.RoutineRepository
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.Routine
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
    historyRepository: HistoryRepository,
    instrumentRepository: InstrumentRepository,
    routineRepository: RoutineRepository,
    settingsRepository: SettingsRepository,
    private val sessionRepository: SessionRepository,
    private val clock: Clock
) : ViewModel() {
    private val pickedId = MutableStateFlow<String?>(null)
    private val grassInstrumentId = MutableStateFlow<String?>(null)

    private val instruments = combine(
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeArchivedInstruments(),
        instrumentRepository.observeDefaultInstrumentId()
    ) { active, archived, defaultId -> Triple(active, archived, defaultId) }

    private val data = combine(
        historyRepository.observeRecords(),
        instruments,
        routineRepository.observeRoutines(),
        sessionRepository.observeActive().map { it != null }.distinctUntilChanged(),
        settingsRepository.settings.map { it.streakMinMinutes to it.homeIcon }.distinctUntilChanged()
    ) { records, (active, archived, defaultId), routines, hasSession, (streakMinutes, homeIcon) ->
        HomeData(records, active, archived, defaultId, routines, hasSession, streakMinutes, homeIcon)
    }

    // 앱을 켠 동안만 기억한다. 새로 열었을 때는 움직이지 않는다.
    private val seen = MutableStateFlow<HomeSeen?>(null)

    val uiState: StateFlow<HomeUiState> = combine(data, pickedId, grassInstrumentId) {
            data,
            picked,
            filter
        ->
        homeUiState(data, picked, filter, clock)
    }.combine(seen) { state, seen ->
        state.copy(celebration = state.seen?.let { homeCelebration(seen, it) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), HomeUiState())

    private val effectChannel = Channel<HomeEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    /** 오늘의 값을 화면이 보여 줬다. 같은 값으로 다시 오면 움직이지 않는다. */
    fun onShown(shown: HomeSeen) {
        seen.value = shown
    }

    fun onPickInstrument(id: String) {
        pickedId.value = id
    }

    fun onGrassFilter(instrumentId: String?) {
        grassInstrumentId.value = instrumentId
    }

    fun onStartFree() = start(uiState.value.selectedId, null)

    fun onStartRoutine(routine: Routine) = start(uiState.value.instrumentFor(routine), routine.id)

    private fun start(instrumentId: String?, routineId: String?) {
        if (instrumentId == null) return
        viewModelScope.launch {
            sessionRepository.start(instrumentId, routineId)
            effectChannel.send(HomeEffect.OpenSession)
        }
    }
}
