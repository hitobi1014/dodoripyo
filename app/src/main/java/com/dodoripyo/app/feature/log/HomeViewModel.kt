package com.dodoripyo.app.feature.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.AchievementRepository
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
    achievementRepository: AchievementRepository,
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
        settingsRepository.settings.map { it.streakMinMinutes }.distinctUntilChanged()
    ) { records, (active, archived, defaultId), routines, hasSession, streakMinutes ->
        HomeData(records, active, archived, defaultId, routines, hasSession, streakMinutes)
    }

    private val withAchievements = data.combine(achievementRepository.observeEarned()) { data, earned ->
        data.copy(achievements = earned)
    }

    val uiState: StateFlow<HomeUiState> = combine(withAchievements, pickedId, grassInstrumentId) {
            data,
            picked,
            filter
        ->
        homeUiState(data, picked, filter, clock)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), HomeUiState())

    private val effectChannel = Channel<HomeEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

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
