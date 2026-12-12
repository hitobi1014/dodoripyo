package com.dodoripyo.app.feature.metronome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.core.audio.MetronomeEngineState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MetronomeViewModel @Inject constructor(private val engine: MetronomeEngine) : ViewModel() {
    val uiState: StateFlow<MetronomeUiState> = engine.state
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), engine.state.value.toUiState())

    fun onTogglePlay() {
        if (engine.state.value.isPlaying) engine.stop() else engine.start()
    }

    fun onBpmChange(bpm: Int) = engine.setBpm(bpm)

    fun onBpmStep(delta: Int) = engine.setBpm(engine.state.value.bpm + delta)

    // 백그라운드 서비스가 생기기 전까지, 화면(Activity)이 완전히 끝나면 소리도 멈춘다.
    override fun onCleared() {
        engine.stop()
    }

    private fun MetronomeEngineState.toUiState() = MetronomeUiState(bpm = bpm, isPlaying = isPlaying)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
