package com.dodoripyo.app.feature.session

import com.dodoripyo.app.core.designsystem.MicPermission
import com.dodoripyo.app.core.designsystem.PitchReading
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.ItemNote
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PracticeAids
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
    data class EditSet(val setId: String, val recentOf: String? = null, val chapterId: String? = null) :
        SessionDialog

    /** 교재 항목에서 이번에 연습할 번호를 고른다. */
    data class Chapters(val entryId: String) : SessionDialog

    /** 항목의 메모 이력. */
    data class Memo(val entryId: String) : SessionDialog
    data class RemoveItem(val entryId: String) : SessionDialog

    /** 완료한 세트가 없어 저장할 기록이 없을 때 끝낼지 묻는다. */
    data object NothingToSave : SessionDialog
}

data class SessionUiState(
    val session: ActiveSession? = null,
    /** 화면을 그리는 시각. 경과 시간은 저장한 시각과의 차이로 계산한다. */
    val now: Long = 0,
    val instrument: Instrument? = null,
    val pickerGroups: List<ItemGroup> = emptyList(),
    val dialog: SessionDialog? = null,
    val shouldAskNotification: Boolean = false,
    val metronome: MiniMetronomeState = MiniMetronomeState(),
    /** 설정에서 고른 미니 메트로놈의 처음 상태. */
    val isMetronomeExpandedByDefault: Boolean = true,
    /** 현재 항목의 지난번 기록. */
    val previous: PreviousRecord? = null,
    /** 항목마다의 메모. 키는 연습 항목 id이고 최근 것부터다. */
    val notes: Map<String, List<ItemNote>> = emptyMap(),
    /** 세트 시트에서 최근 기록을 펼쳤을 때 보여 줄 기록. */
    val recentRecords: List<RecentRecord> = emptyList(),
    val tuner: SessionTunerState = SessionTunerState()
) {
    val currentEntry: SessionEntry? get() = session?.let { it.entries.getOrNull(it.clock.currentIndex) }
}

/** 연습 중 튜너. */
data class SessionTunerState(
    val isOn: Boolean = false,
    val permission: MicPermission = MicPermission.UNKNOWN,
    val micFailed: Boolean = false,
    val pitch: PitchReading = PitchReading()
)

data class MiniMetronomeState(
    val settings: MetronomeSettings = MetronomeSettings(),
    val isPlaying: Boolean = false,
    /** 지금 들리는 박(0부터). */
    val beat: Int? = null,
    /** 곡 항목의 구간. */
    val sections: SectionPlayback = SectionPlayback(),
    val isCountIn: Boolean = false,
    /** 예비 박과, 이 항목에서만 쓰는 템포 올리기. */
    val aids: PracticeAids = PracticeAids(),
    val isPolyrhythm: Boolean = false,
    val polyrhythm: Polyrhythm = Polyrhythm(),
    /** 폴리리듬 윗줄의 지금 칸. 아랫줄은 [beat]다. */
    val upperBeat: Int? = null,
    /** 들린 박의 순번. 박 칸의 움직임은 이 값이 바뀔 때 시작한다. */
    val beatCount: Long = 0,
    /** 곡 항목이라 지금 설정을 곡에 저장할 수 있는지. */
    val canSaveToSong: Boolean = false
) {
    private val playingSection: TempoSection? get() = sections.current.takeIf { sections.isActive }

    val bpm: Int get() = if (isPolyrhythm) polyrhythm.bpm else playingSection?.bpm ?: settings.bpm
    val rhythm: Rhythm get() = playingSection?.rhythm ?: settings.rhythm
}

sealed interface SessionEffect {
    data object Close : SessionEffect

    /** 메트로놈 설정을 곡에 저장했다. 구간이 있는 곡이면 BPM과 리듬은 빠진다. */
    data class SavedToSong(val title: String, val hasSections: Boolean) : SessionEffect

    /** [resumeOnContinue]는 요약에서 계속 연습할 때 일시정지를 풀지 여부. */
    data class OpenSummary(val resumeOnContinue: Boolean) : SessionEffect
}
