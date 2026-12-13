package com.dodoripyo.app.feature.metronome

import com.dodoripyo.app.domain.model.MetronomeSettings

data class MetronomeUiState(
    val settings: MetronomeSettings = MetronomeSettings(),
    val isPlaying: Boolean = false,
    val currentBeat: Int? = null
) {
    val tempoMarking: TempoMarking get() = TempoMarking.of(settings.bpm)
}
