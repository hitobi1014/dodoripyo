package com.dodoripyo.app.feature.log

import com.dodoripyo.app.domain.model.Instrument
import java.time.LocalDate

/** 하루치 기록. */
data class RecordDay(val date: LocalDate, val records: List<RecordSummary>)

data class RecordListUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val instruments: List<Instrument> = emptyList(),
    val instrumentId: String? = null,
    /** 처음에 보여 줄 날짜. */
    val startDate: LocalDate? = null,
    /** 최신순. */
    val days: List<RecordDay> = emptyList()
)

/**
 * [date]의 머리글이 목록에서 몇 번째 줄인지. 그날 기록이 없으면 그보다 앞선 가장 가까운 날,
 * 그것도 없으면 가장 오래된 날이다.
 */
fun startIndexOf(days: List<RecordDay>, date: LocalDate): Int {
    val found = days.indexOfFirst { it.date <= date }
    val day = if (found >= 0) found else days.lastIndex
    return days.take(day.coerceAtLeast(0)).sumOf { it.records.size + 1 }
}
