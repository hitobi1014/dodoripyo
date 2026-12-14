package com.dodoripyo.app.feature.log

import com.dodoripyo.app.domain.model.PracticedItem
import java.time.LocalDate
import java.time.LocalTime

data class SessionDetailUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val date: LocalDate = LocalDate.MIN,
    val startTime: LocalTime = LocalTime.MIDNIGHT,
    val minutes: Int = 0,
    val instrumentName: String = "",
    val routineName: String? = null,
    val isManual: Boolean = false,
    val xp: Int = 0,
    val items: List<PracticedItem> = emptyList(),
    /** 입력 중인 메모. */
    val memo: String = "",
    val isMemoChanged: Boolean = false
)

sealed interface SessionDetailEffect {
    /** 지웠거나 없는 기록이라 화면을 닫는다. */
    data object Close : SessionDetailEffect
}
