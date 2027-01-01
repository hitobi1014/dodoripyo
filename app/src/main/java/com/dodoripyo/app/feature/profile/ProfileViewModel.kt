package com.dodoripyo.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.AchievementRepository
import com.dodoripyo.app.data.repository.HistoryRepository
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.domain.model.NewInstrument
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ProfileViewModel @Inject constructor(
    historyRepository: HistoryRepository,
    private val instrumentRepository: InstrumentRepository,
    achievementRepository: AchievementRepository
) : ViewModel() {
    val uiState: StateFlow<ProfileUiState> = combine(
        historyRepository.observeRecords(),
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeDefaultInstrumentId(),
        achievementRepository.observeEarned(),
        ::profileUiState
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), ProfileUiState())

    /** 목록에서 고른 악기를 내 악기에 더하고 기본 악기로 정한다. */
    fun onDefaultInstrumentAdd(new: NewInstrument) {
        if (new.name.isBlank()) return
        viewModelScope.launch { instrumentRepository.setDefault(instrumentRepository.addOrRestore(new)) }
    }

    fun onDefaultInstrumentChange(id: String) {
        viewModelScope.launch { instrumentRepository.setDefault(id) }
    }
}
