package com.dodoripyo.app.feature.log

import androidx.compose.foundation.layout.size
import com.dodoripyo.app.domain.model.Instrument
import java.time.LocalDate

/** 하루치 기록. */
data class RecordDay(val date: LocalDate, val records: List<RecordSummary>)

enum class RecordView { CALENDAR, LIST }

data class RecordListUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val instruments: List<Instrument> = emptyList(),
    val instrumentId: String? = null,
    val view: RecordView = RecordView.CALENDAR,
    val month: RecordMonth? = null,
    /** 달력에서 고른 날. */
    val selectedDate: LocalDate? = null,
    /** 최신순. */
    val days: List<RecordDay> = emptyList()
) {
    val selectedRecords: List<RecordSummary>
        get() = days.firstOrNull { it.date == selectedDate }?.records.orEmpty()
}

/**
 * [date]의 머리글이 목록에서 몇 번째 줄인지. 그날 기록이 없으면 그보다 앞선 가장 가까운 날,
 * 그것도 없으면 가장 오래된 날이다.
 */
fun startIndexOf(days: List<RecordDay>, date: LocalDate): Int {
    val found = days.indexOfFirst { it.date <= date }
    val day = if (found >= 0) found else days.lastIndex
    return days.take(day.coerceAtLeast(0)).sumOf { it.records.size + 1 }
}
