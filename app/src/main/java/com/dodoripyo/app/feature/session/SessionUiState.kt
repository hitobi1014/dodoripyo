package com.dodoripyo.app.feature.session

import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.ItemGroup

data class SessionUiState(
    val session: ActiveSession? = null,
    /** 화면을 그리는 시각. 경과 시간은 저장한 시각과의 차이로 계산한다. */
    val now: Long = 0,
    val pickerGroups: List<ItemGroup> = emptyList(),
    val isPickerOpen: Boolean = false,
    val isConfirmingFinish: Boolean = false
)

sealed interface SessionEffect {
    data object Close : SessionEffect
}
