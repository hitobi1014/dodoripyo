package com.dodoripyo.app.feature.session

import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.PreviousRecord
import com.dodoripyo.app.domain.model.SessionEntry

sealed interface SessionDialog {
    data object Picker : SessionDialog
    data object Items : SessionDialog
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
    val shouldAskNotification: Boolean = false,
    val metronome: MiniMetronomeState = MiniMetronomeState(),
    /** 현재 항목의 지난번 기록. */
    val previous: PreviousRecord? = null
) {
    val currentEntry: SessionEntry? get() = session?.let { it.entries.getOrNull(it.clock.currentIndex) }
}

data class MiniMetronomeState(
    val settings: MetronomeSettings = MetronomeSettings(),
    val isPlaying: Boolean = false,
    /** 지금 들리는 박(0부터). */
    val beat: Int? = null
)

sealed interface SessionEffect {
    data object Close : SessionEffect

    /** [resumeOnContinue]는 요약에서 계속 연습할 때 일시정지를 풀지 여부. */
    data class OpenSummary(val resumeOnContinue: Boolean) : SessionEffect
}
