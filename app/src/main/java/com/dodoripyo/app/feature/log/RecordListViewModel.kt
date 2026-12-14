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

private const val KEY_INSTRUMENT = "instrumentId"

@HiltViewModel
class RecordListViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    historyRepository: HistoryRepository,
    instrumentRepository: InstrumentRepository,
    clock: Clock
) : ViewModel() {
    // 라우트 인자 이름과 같다.
    private val startDate: LocalDate? = savedStateHandle.get<String>("date")?.let { LocalDate.parse(it) }

    val uiState: StateFlow<RecordListUiState> = combine(
        historyRepository.observeRecords(),
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeArchivedInstruments(),
        savedStateHandle.getStateFlow<String?>(KEY_INSTRUMENT, null)
    ) { records, active, archived, instrumentId ->
        val filter = instrumentId?.takeIf { id -> active.any { it.id == id } }
        val shown = records.filter { filter == null || it.instrumentId == filter }
        RecordListUiState(
            isLoading = false,
            today = LocalDate.now(clock),
            instruments = active,
            instrumentId = filter,
            startDate = startDate,
            days = summaries(shown, active + archived, clock).groupBy { it.date }
                .map { (date, list) -> RecordDay(date, list) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), RecordListUiState())

    fun onFilter(instrumentId: String?) {
        savedStateHandle[KEY_INSTRUMENT] = instrumentId
    }
}
