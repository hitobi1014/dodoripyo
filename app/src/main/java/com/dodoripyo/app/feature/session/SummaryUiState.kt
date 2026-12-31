package com.dodoripyo.app.feature.session

import com.dodoripyo.app.domain.model.ChapterRef
import com.dodoripyo.app.domain.model.SessionSavedResult

/** 연습한 항목 한 줄. [reps]는 횟수형 항목의 회수 합이다. */
data class SummaryItem(
    val id: String,
    val name: String,
    /** 교재 항목이면 연습한 번호. */
    val numbers: List<Int>,
    val categoryName: String,
    val isSongCategory: Boolean,
    val setCount: Int,
    val reps: Int?,
    val seconds: Int,
    val bpm: Int?
)

/** 미완료 세트가 하나뿐일 때 어느 것인지. */
data class IncompleteSet(val itemName: String, val number: Int, val chapter: ChapterRef? = null)

data class SummaryUiState(
    val isLoading: Boolean = true,
    val activeSeconds: Int = 0,
    val doneSetCount: Int = 0,
    val xp: Int = 0,
    val incompleteCount: Int = 0,
    val onlyIncomplete: IncompleteSet? = null,
    val items: List<SummaryItem> = emptyList(),
    val memo: String = "",
    val isAskingRoutine: Boolean = false,
    val isAskingDiscard: Boolean = false,
    /** 저장한 뒤에 채워지고, 그때는 얻은 것을 보여 준다. */
    val result: SessionSavedResult? = null
)

sealed interface SummaryEffect {
    /** 진행 화면으로 돌아간다. */
    data object Continue : SummaryEffect

    /** 저장했거나 버린 뒤에 화면을 닫는다. */
    data object Closed : SummaryEffect
}
