package com.dodoripyo.app.feature.metronome

import com.dodoripyo.app.core.audio.MetronomeEngine

data class MetronomeUiState(
    val bpm: Int = MetronomeEngine.DEFAULT_BPM,
    val isPlaying: Boolean = false,
    val minBpm: Int = MetronomeEngine.MIN_BPM,
    val maxBpm: Int = MetronomeEngine.MAX_BPM
)
