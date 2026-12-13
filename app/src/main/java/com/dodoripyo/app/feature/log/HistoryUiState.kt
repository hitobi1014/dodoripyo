package com.dodoripyo.app.feature.log

import java.time.LocalDate

data class HistoryUiState(
    val isLoading: Boolean = true,
    /** 이 날의 기록만 보여 준다. null이면 전체. */
    val date: LocalDate? = null,
    val today: LocalDate = LocalDate.MIN,
    val records: List<RecordSummary> = emptyList()
)
