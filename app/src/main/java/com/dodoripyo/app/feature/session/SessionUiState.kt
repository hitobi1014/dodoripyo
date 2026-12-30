package com.dodoripyo.app.feature.session

import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.PreviousRecord
import com.dodoripyo.app.domain.model.RecentRecord
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.SectionPlayback
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.TempoSection

sealed interface SessionDialog {
    /** [replaceEntryId]가 있으면 그 항목을 고른 항목으로 바꾸고, 없으면 여러 항목을 뒤에 더한다. */
    data class Picker(val replaceEntryId: String? = null) : SessionDialog
    data object Items : SessionDialog

    /** [recentOf]가 있으면 시트가 그 항목의 최근 기록을 보여 준다. */
    data class EditSet(val setId: String, val recentOf: String? = null) : SessionDialog
    data class Memo(val entryId: String) : SessionDialog
    data class RemoveItem(val entryId: String) : SessionDialog

    /** 완료한 세트가 없어 저장할 기록이 없을 때 끝낼지 묻는다. */
    data object NothingToSave : SessionDialog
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
    /** 설정에서 고른 미니 메트로놈의 처음 상태. */
    val isMetronomeExpandedByDefault: Boolean = true,
    /** 현재 항목의 지난번 기록. */
    val previous: PreviousRecord? = null,
    /** 세트 시트에서 최근 기록을 펼쳤을 때 보여 줄 기록. */
    val recentRecords: List<RecentRecord> = emptyList()
) {
    val currentEntry: SessionEntry? get() = session?.let { it.entries.getOrNull(it.clock.currentIndex) }
}

data class MiniMetronomeState(
    val settings: MetronomeSettings = MetronomeSettings(),
    val isPlaying: Boolean = false,
    /** 지금 들리는 박(0부터). */
    val beat: Int? = null,
    /** 곡 항목의 구간. */
    val sections: SectionPlayback = SectionPlayback()
) {
    private val playingSection: TempoSection? get() = sections.current.takeIf { sections.isActive }

    val bpm: Int get() = playingSection?.bpm ?: settings.bpm
    val rhythm: Rhythm get() = playingSection?.rhythm ?: settings.rhythm
}

sealed interface SessionEffect {
    data object Close : SessionEffect

    /** [resumeOnContinue]는 요약에서 계속 연습할 때 일시정지를 풀지 여부. */
    data class OpenSummary(val resumeOnContinue: Boolean) : SessionEffect
}
