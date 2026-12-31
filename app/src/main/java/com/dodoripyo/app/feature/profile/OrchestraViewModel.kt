package com.dodoripyo.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.HistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class OrchestraViewModel @Inject constructor(historyRepository: HistoryRepository, clock: Clock) : ViewModel() {
    val uiState: StateFlow<OrchestraUiState> = historyRepository.observeRecords()
        .map { orchestraUiState(it, clock) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), OrchestraUiState())
}
