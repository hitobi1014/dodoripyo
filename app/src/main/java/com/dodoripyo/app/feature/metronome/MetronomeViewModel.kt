package com.dodoripyo.app.feature.metronome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.core.audio.MetronomeEngineState
import com.dodoripyo.app.service.PracticeServiceController
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MetronomeViewModel @Inject constructor(
    private val engine: MetronomeEngine,
    private val serviceController: PracticeServiceController
) : ViewModel() {
    val uiState: StateFlow<MetronomeUiState> = engine.state
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), engine.state.value.toUiState())

    // 재생과 정지는 서비스가 엔진을 켜고 끈다. 화면을 닫아도 서비스가 소리를 이어 간다.
    fun onTogglePlay() {
        if (engine.state.value.isPlaying) serviceController.stopMetronome() else serviceController.startMetronome()
    }

    fun onBpmChange(bpm: Int) = engine.setBpm(bpm)

    fun onBpmStep(delta: Int) = engine.setBpm(engine.state.value.bpm + delta)

    private fun MetronomeEngineState.toUiState() = MetronomeUiState(bpm = bpm, isPlaying = isPlaying)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
