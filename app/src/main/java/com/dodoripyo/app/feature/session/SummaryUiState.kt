package com.dodoripyo.app.feature.session

/** 연습한 항목 한 줄. [reps]는 횟수형 항목의 회수 합이다. */
data class SummaryItem(
    val id: String,
    val name: String,
    val categoryName: String,
    val isSongCategory: Boolean,
    val setCount: Int,
    val reps: Int?,
    val seconds: Int,
    val bpm: Int?
)

/** 미완료 세트가 하나뿐일 때 어느 것인지. */
data class IncompleteSet(val itemName: String, val number: Int)

data class SummaryUiState(
    val isLoading: Boolean = true,
    val activeSeconds: Int = 0,
    val doneSetCount: Int = 0,
    val xp: Int = 0,
    val incompleteCount: Int = 0,
    val onlyIncomplete: IncompleteSet? = null,
    val items: List<SummaryItem> = emptyList(),
    val memo: String = "",
    val isAskingRoutine: Boolean = false
)

sealed interface SummaryEffect {
    /** 진행 화면으로 돌아간다. */
    data object Continue : SummaryEffect

    data object Saved : SummaryEffect
}
