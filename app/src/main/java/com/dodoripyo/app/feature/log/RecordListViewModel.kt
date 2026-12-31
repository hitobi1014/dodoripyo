package com.dodoripyo.app.feature.log

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.HistoryRepository
import com.dodoripyo.app.data.repository.InstrumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

// 라우트 인자 이름과 같다.
private const val KEY_INSTRUMENT = "instrumentId"
private const val KEY_DATE = "date"
private const val KEY_MONTH = "month"
private const val KEY_VIEW = "view"

@HiltViewModel
class RecordListViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    historyRepository: HistoryRepository,
    instrumentRepository: InstrumentRepository,
    private val clock: Clock
) : ViewModel() {
    private val instruments = combine(
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeArchivedInstruments()
    ) { active, archived -> active to archived }

    // 달과 날짜는 "2026-03", "2026-03-10" 모양으로 남겨 화면을 되살려도 보던 곳이 나온다.
    private val shownDay = combine(
        savedStateHandle.getStateFlow<String?>(KEY_DATE, null),
        savedStateHandle.getStateFlow<String?>(KEY_MONTH, null)
    ) { date, month -> date?.let { LocalDate.parse(it) } to month?.let { YearMonth.parse(it) } }

    val uiState: StateFlow<RecordListUiState> = combine(
        historyRepository.observeRecords(),
        instruments,
        savedStateHandle.getStateFlow<String?>(KEY_INSTRUMENT, null),
        shownDay,
        savedStateHandle.getStateFlow(KEY_VIEW, RecordView.CALENDAR.name)
    ) { records, (active, archived), instrumentId, (date, month), view ->
        val today = LocalDate.now(clock)
        val all = active + archived
        val filter = instrumentId?.takeIf { id -> all.any { it.id == id } }
        val summaries = summaries(records, all, clock)
        val shown = summaries.filter { filter == null || it.instrumentId == filter }
        val shownMonth = month ?: YearMonth.from(date ?: today)
        RecordListUiState(
            isLoading = false,
            today = today,
            // 보관한 악기는 달력에서 골랐을 때만 칩으로 보인다.
            instruments = active + archived.filter { it.id == filter },
            instrumentId = filter,
            view = RecordView.valueOf(view),
            month = recordMonth(shownMonth, summaries, filter),
            selectedDate = date ?: dayToSelect(shownMonth, today, shown.map { it.date }),
            days = shown.groupBy { it.date }.map { (day, list) -> RecordDay(day, list) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), RecordListUiState())

    fun onFilter(instrumentId: String?) {
        savedStateHandle[KEY_INSTRUMENT] = instrumentId
    }

    fun onView(view: RecordView) {
        savedStateHandle[KEY_VIEW] = view.name
    }

    /** 달을 넘기면 고른 날을 지워 그 달에 맞는 날을 새로 고른다. */
    fun onMonth(month: YearMonth) {
        savedStateHandle[KEY_DATE] = null
        savedStateHandle[KEY_MONTH] = month.toString()
    }

    fun onDay(date: LocalDate) {
        savedStateHandle[KEY_MONTH] = YearMonth.from(date).toString()
        savedStateHandle[KEY_DATE] = date.toString()
    }
}
