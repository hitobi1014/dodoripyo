package com.dodoripyo.app.feature.metronome

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.data.repository.SongRepository
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.PracticeAids
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.TempoTrainer
import com.dodoripyo.app.domain.model.withMetronome
import com.dodoripyo.app.service.PracticeServiceController
import com.dodoripyo.app.service.SongMetronomeLoader
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MetronomeViewModel @Inject constructor(
    private val engine: MetronomeEngine,
    private val serviceController: PracticeServiceController,
    private val settingsRepository: SettingsRepository,
    private val songRepository: SongRepository,
    private val songLoader: SongMetronomeLoader
) : ViewModel() {
    private val tapTempo = TapTempo()

    private val isSongSheetOpen = MutableStateFlow(false)
    private val effectChannel = Channel<MetronomeEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    private val songs = songRepository.observeSongs()

    // 보관한 곡은 선택이 없는 것으로 본다.
    private val selectedSong = combine(songs, settingsRepository.metronomeSongId) { list, id ->
        list.firstOrNull { it.id == id }
    }

    val uiState: StateFlow<MetronomeUiState> = combine(
        engine.state,
        engine.currentBeat,
        selectedSong,
        songs,
        isSongSheetOpen
    ) { state, beat, selected, list, sheetOpen ->
        MetronomeUiState(
            settings = state.settings,
            isPlaying = state.isPlaying,
            currentBeat = beat,
            isCountIn = state.isCountIn,
            selectedSong = selected,
            songs = list.sortedByDescending { it.updatedAt },
            isSongSheetOpen = sheetOpen
        )
    }.combine(settingsRepository.practiceAids) { state, aids ->
        state.copy(aids = aids)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        // 첫 화면에 기본값(120, 4/4)이 잠깐 보이지 않게 엔진의 지금 값으로 시작한다.
        MetronomeUiState(settings = engine.state.value.settings, isPlaying = engine.state.value.isPlaying)
    )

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
        if (engine.state.value.isPlaying) {
            serviceController.stopMetronome()
            return
        }
        viewModelScope.launch {
            engine.prepare(settingsRepository.practiceAids.first())
            serviceController.startMetronome()
        }
    }

    fun onCountInChange(bars: Int) = editAids { it.copy(countInBars = bars) }

    fun onTrainerChange(trainer: TempoTrainer) {
        if (!trainer.isOn) engine.cancelTrainer()
        editAids { it.copy(trainer = trainer) }
    }

    private fun editAids(transform: (PracticeAids) -> PracticeAids) {
        viewModelScope.launch {
            settingsRepository.savePracticeAids(transform(settingsRepository.practiceAids.first()))
        }
    }

    fun onBpmChange(bpm: Int) = update { it.copy(bpm = bpm) }

    fun onBpmStep(delta: Int) = update { it.copy(bpm = it.bpm + delta) }

    fun onTapTempo() {
        val bpm = tapTempo.tap(SystemClock.elapsedRealtime()) ?: return
        onBpmChange(bpm)
    }

    fun onTimeSignatureChange(beats: Int, unit: Int) = update { it.withTimeSignature(beats, unit) }

    fun onRhythmChange(rhythm: Rhythm) = update { it.copy(rhythm = rhythm) }

    fun onBeatTap(beat: Int) = update { it.withAccentTapped(beat) }

    fun onSoundChange(sound: ClickSound) = update { it.copy(sound = sound) }

    fun onVolumeChange(volume: Float) = update { it.copy(volume = volume) }

    fun onLoadSong() {
        isSongSheetOpen.value = true
    }

    fun onSongSheetDismiss() {
        isSongSheetOpen.value = false
    }

    /** [song]이 null이면 선택을 해제한다. 설정 값은 그대로 둔다. */
    fun onSongSelect(song: Song?) {
        isSongSheetOpen.value = false
        viewModelScope.launch {
            if (song == null) settingsRepository.setMetronomeSongId(null) else songLoader.load(song)
        }
    }

    fun onSaveToSong() {
        viewModelScope.launch {
            val song = selectedSong.first()
            if (song == null) {
                effectChannel.send(MetronomeEffect.CreateSong)
                return@launch
            }
            songRepository.save(song.withMetronome(engine.state.value.settings))
            effectChannel.send(MetronomeEffect.Saved(song.title))
        }
    }

    private fun update(transform: (MetronomeSettings) -> MetronomeSettings) = engine.updateSettings(transform)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
