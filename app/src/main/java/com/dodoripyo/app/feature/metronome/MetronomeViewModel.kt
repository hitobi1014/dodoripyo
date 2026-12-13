package com.dodoripyo.app.feature.metronome

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.service.PracticeServiceController
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MetronomeViewModel @Inject constructor(
    private val engine: MetronomeEngine,
    private val serviceController: PracticeServiceController,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val tapTempo = TapTempo()

    val uiState: StateFlow<MetronomeUiState> = combine(engine.state, engine.currentBeat) { state, beat ->
        MetronomeUiState(settings = state.settings, isPlaying = state.isPlaying, currentBeat = beat)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), MetronomeUiState())

    init {
        viewModelScope.launch {
            // 재생 중이면 엔진이 이미 최신 값을 갖고 있다.
            if (!engine.state.value.isPlaying) {
                val saved = settingsRepository.metronome.first()
                engine.updateSettings { saved }
            }
            // 저장이 밀리면 중간 값은 건너뛰고 마지막 값을 쓴다.
            engine.state.map { it.settings }
                .distinctUntilChanged()
                .conflate()
                .collect { settingsRepository.saveMetronome(it) }
        }
    }

    // 재생과 정지는 서비스가 엔진을 켜고 끈다. 화면을 닫아도 서비스가 소리를 이어 간다.
    fun onTogglePlay() {
        if (engine.state.value.isPlaying) serviceController.stopMetronome() else serviceController.startMetronome()
    }

    fun onBpmChange(bpm: Int) = update { it.copy(bpm = bpm) }

    fun onBpmStep(delta: Int) = update { it.copy(bpm = it.bpm + delta) }

    fun onTapTempo() {
        val bpm = tapTempo.tap(SystemClock.elapsedRealtime()) ?: return
        onBpmChange(bpm)
    }

    fun onBeatsPerBarChange(beats: Int) = update { it.copy(beatsPerBar = beats) }

    fun onSubdivisionChange(subdivision: Int) = update { it.copy(subdivision = subdivision) }

    fun onAccentFirstToggle() = update { it.copy(accentFirst = !it.accentFirst) }

    fun onSoundChange(sound: ClickSound) = update { it.copy(sound = sound) }

    fun onVolumeChange(volume: Float) = update { it.copy(volume = volume) }

    // 곡 연동은 M2-5에서 연결한다.
    fun onLoadSong() = Unit

    fun onSaveToSong() = Unit

    private fun update(transform: (MetronomeSettings) -> MetronomeSettings) = engine.updateSettings(transform)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
