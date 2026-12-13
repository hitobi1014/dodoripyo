package com.dodoripyo.app.feature.session

import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.SessionEntry

sealed interface SessionDialog {
    data object Picker : SessionDialog
    data object Items : SessionDialog
    data object Finish : SessionDialog
    data class EditSet(val setId: String) : SessionDialog
    data class Memo(val entryId: String) : SessionDialog
}

data class SessionUiState(
    val session: ActiveSession? = null,
    /** 화면을 그리는 시각. 경과 시간은 저장한 시각과의 차이로 계산한다. */
    val now: Long = 0,
    val instrumentName: String = "",
    val pickerGroups: List<ItemGroup> = emptyList(),
    val dialog: SessionDialog? = null,
    val shouldAskNotification: Boolean = false
) {
    val currentEntry: SessionEntry? get() = session?.let { it.entries.getOrNull(it.clock.currentIndex) }
}

sealed interface SessionEffect {
    data object Close : SessionEffect
}
