package com.dodoripyo.app.feature.metronome

import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.PracticeAids
import com.dodoripyo.app.domain.model.Song

data class MetronomeUiState(
    val settings: MetronomeSettings = MetronomeSettings(),
    val isPlaying: Boolean = false,
    val currentBeat: Int? = null,
    val isCountIn: Boolean = false,
    val aids: PracticeAids = PracticeAids(),
    /** 선택된 곡. "곡에 저장"이 이 곡을 고친다. */
    val selectedSong: Song? = null,
    val songs: List<Song> = emptyList(),
    val isSongSheetOpen: Boolean = false
) {
    val tempoMarking: TempoMarking get() = TempoMarking.of(settings.bpm)
}

sealed interface MetronomeEffect {
    data class Saved(val title: String) : MetronomeEffect

    /** 선택된 곡이 없어 새 곡 화면을 연다. */
    data object CreateSong : MetronomeEffect
}
