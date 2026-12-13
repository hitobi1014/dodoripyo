package com.dodoripyo.app.feature.log

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.HistoryRepository
import com.dodoripyo.app.data.repository.InstrumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class HistoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    historyRepository: HistoryRepository,
    instrumentRepository: InstrumentRepository,
    clock: Clock
) : ViewModel() {
    private val date: LocalDate? = savedStateHandle.get<String>("date")?.let { LocalDate.parse(it) }

    val uiState: StateFlow<HistoryUiState> = combine(
        historyRepository.observeRecords(),
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeArchivedInstruments()
    ) { records, active, archived ->
        val shown = records.filter { date == null || it.date(clock) == date }
        HistoryUiState(false, date, LocalDate.now(clock), summaries(shown, active + archived, clock))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), HistoryUiState(date = date))
}
