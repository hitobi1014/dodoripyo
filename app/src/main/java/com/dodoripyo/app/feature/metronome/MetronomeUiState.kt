package com.dodoripyo.app.feature.metronome

import com.dodoripyo.app.core.designsystem.TempoMarking
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PracticeAids
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.SectionPlayback
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.TempoSection

data class MetronomeUiState(
    val settings: MetronomeSettings = MetronomeSettings(),
    val isPlaying: Boolean = false,
    val currentBeat: Int? = null,
    val isCountIn: Boolean = false,
    /** 선택된 곡의 구간. 구간 재생 중에는 BPM과 리듬을 구간이 정한다. */
    val sections: SectionPlayback = SectionPlayback(),
    val aids: PracticeAids = PracticeAids(),
    /** 선택된 곡. "곡에 저장"이 이 곡을 고친다. */
    val selectedSong: Song? = null,
    val songs: List<Song> = emptyList(),
    val isSongSheetOpen: Boolean = false,
    /** 폴리리듬 화면을 보여 줄지. 재생 중에는 지금 울리는 쪽을 따른다. */
    val isPolyrhythm: Boolean = false,
    val polyrhythm: Polyrhythm = Polyrhythm(),
    /** 폴리리듬 윗줄의 지금 칸. 아랫줄은 [currentBeat]다. */
    val currentUpperBeat: Int? = null,
    /** 들린 박의 순번. 박 칸의 움직임은 이 값이 바뀔 때 시작한다. */
    val beatCount: Long = 0
) {
    /** 지금 울리는(정지 중이면 처음 울릴) 속도와 리듬. */
    val bpm: Int get() = playingSection?.bpm ?: settings.bpm
    val rhythm: Rhythm get() = playingSection?.rhythm ?: settings.rhythm

    /** 지금 울리는 박 하나의 길이(ms). */
    val beatMs: Int get() = settings.beatMsFor(bpm)

    val tempoMarking: TempoMarking get() = TempoMarking.of(bpm)

    private val playingSection: TempoSection? get() = sections.current.takeIf { sections.isActive }
}

sealed interface MetronomeEffect {
    data class Saved(val title: String) : MetronomeEffect

    /** 구간이 있는 곡이라 BPM과 리듬은 저장하지 않았다. */
    data class SavedWithoutTempo(val title: String) : MetronomeEffect

    /** 선택된 곡이 없어 새 곡 화면을 연다. */
    data object CreateSong : MetronomeEffect
}
