package com.dodoripyo.app.feature.metronome

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.core.audio.ClickPreviewPlayer
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.core.audio.MetronomeEngineState
import com.dodoripyo.app.core.common.TapTempo
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.data.repository.SongRepository
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.PolyrhythmLine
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
    private val previewPlayer: ClickPreviewPlayer,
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
            sections = state.sections,
            selectedSong = selected,
            songs = list.sortedByDescending { it.updatedAt },
            isSongSheetOpen = sheetOpen,
            isPolyrhythm = state.showsPolyrhythm,
            polyrhythm = state.polyrhythm
        )
    }.combine(settingsRepository.practiceAids) { state, aids ->
        state.copy(aids = aids)
    }.combine(engine.currentUpperBeat) { state, upperBeat ->
        state.copy(currentUpperBeat = upperBeat)
    }.combine(engine.beatCount) { state, count ->
        state.copy(beatCount = count)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        // 첫 화면에 기본값(120, 4/4)이 잠깐 보이지 않게 엔진의 지금 값으로 시작한다.
        engine.state.value.let {
            MetronomeUiState(
                settings = it.settings,
                isPlaying = it.isPlaying,
                sections = it.sections,
                isPolyrhythm = it.showsPolyrhythm,
                polyrhythm = it.polyrhythm
            )
        }
    )

    init {
        viewModelScope.launch {
            settingsRepository.practiceAids.map { it.loopSections }
                .distinctUntilChanged()
                .collect { engine.setSectionLoop(it) }
        }
        viewModelScope.launch {
            // 재생 중이면 엔진이 이미 최신 값을 갖고 있다.
            if (!engine.state.value.isPlaying) {
                val saved = settingsRepository.metronome.first()
                engine.updateSettings { saved }
            }
            // 앱을 다시 켰거나 선택한 곡의 구간을 고쳤으면 엔진에도 올린다.
            launch {
                selectedSong.map { it?.sections.orEmpty() }.distinctUntilChanged().collect { sections ->
                    if (sections != engine.state.value.sections.sections) engine.setSections(sections)
                }
            }
            // 저장이 밀리면 중간 값은 건너뛰고 마지막 값을 쓴다.
            engine.state.map { it.settings }
                .distinctUntilChanged()
                .conflate()
                .collect { settingsRepository.saveMetronome(it) }
        }
        viewModelScope.launch {
            if (!engine.state.value.isPolyrhythmPlaying) {
                val saved = settingsRepository.polyrhythm.first()
                engine.updatePolyrhythm { saved }
            }
            engine.state.map { it.polyrhythm }
                .distinctUntilChanged()
                .conflate()
                .collect { settingsRepository.savePolyrhythm(it) }
        }
    }

    // 재생과 정지는 서비스가 엔진을 켜고 끈다. 화면을 닫아도 서비스가 소리를 이어 간다.
    fun onTogglePlay() {
        val state = engine.state.value
        if (state.isPlaying) {
            // 멈춘 뒤에도 방금 울리던 쪽 화면에 머문다.
            engine.updatePolyrhythm { it.copy(isSelected = state.isPolyrhythmPlaying) }
            serviceController.stopMetronome()
            return
        }
        previewPlayer.stop()
        viewModelScope.launch {
            engine.prepare(settingsRepository.practiceAids.first(), isPolyrhythm = state.polyrhythm.isSelected)
            serviceController.startMetronome()
        }
    }

    /** 기본과 폴리리듬을 바꾼다. 재생 중이면 멈춘다. */
    fun onModeChange(isPolyrhythm: Boolean) {
        val state = engine.state.value
        if (state.isPlaying && state.isPolyrhythmPlaying != isPolyrhythm) serviceController.stopMetronome()
        engine.updatePolyrhythm { it.copy(isSelected = isPolyrhythm) }
    }

    fun onPolyrhythmBpmChange(bpm: Int) = engine.updatePolyrhythm { it.copy(bpm = bpm) }

    fun onPolyrhythmBpmStep(delta: Int) = engine.updatePolyrhythm { it.copy(bpm = it.bpm + delta) }

    fun onRatioSelect(upper: Int, lower: Int) = engine.updatePolyrhythm { it.withCounts(upper, lower) }

    fun onUpperLineChange(line: PolyrhythmLine) = engine.updatePolyrhythm { it.copy(upper = line) }

    fun onLowerLineChange(line: PolyrhythmLine) = engine.updatePolyrhythm { it.copy(lower = line) }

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

    fun onBpmChange(bpm: Int) = updateTempo { it.copy(bpm = bpm) }

    fun onBpmStep(delta: Int) = updateTempo { it.copy(bpm = it.bpm + delta) }

    fun onTapTempo() {
        val bpm = tapTempo.tap(SystemClock.elapsedRealtime()) ?: return
        if (engine.state.value.showsPolyrhythm) onPolyrhythmBpmChange(bpm) else onBpmChange(bpm)
    }

    fun onTimeSignatureChange(beats: Int, unit: Int) = update { it.withTimeSignature(beats, unit) }

    fun onRhythmChange(rhythm: Rhythm) = updateTempo { it.copy(rhythm = rhythm) }

    fun onSectionsOnChange(isOn: Boolean) = engine.setSectionsOn(isOn)

    fun onSectionSelect(index: Int) = engine.startFromSection(index)

    fun onSectionLoopChange(isLoop: Boolean) = editAids { it.copy(loopSections = isLoop) }

    fun onBeatTap(beat: Int) = update { it.withAccentTapped(beat) }

    fun onSoundChange(sound: ClickSound) {
        update { it.copy(sound = sound) }
        preview(sound, engine.state.value.settings.volume)
    }

    fun onUpperSoundChange(sound: ClickSound) {
        engine.updatePolyrhythm { it.copy(upper = it.upper.copy(sound = sound)) }
        preview(sound, engine.state.value.polyrhythm.upper.volume)
    }

    fun onLowerSoundChange(sound: ClickSound) {
        engine.updatePolyrhythm { it.copy(lower = it.lower.copy(sound = sound)) }
        preview(sound, engine.state.value.polyrhythm.lower.volume)
    }

    // 재생 중이면 다음 박부터 새 소리로 들리므로 따로 들려주지 않는다.
    private fun preview(sound: ClickSound, volume: Float) {
        if (!engine.state.value.isPlaying) previewPlayer.play(sound, volume)
    }

    override fun onCleared() = previewPlayer.stop()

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
            effectChannel.send(
                if (song.sections.isEmpty()) {
                    MetronomeEffect.Saved(song.title)
                } else {
                    MetronomeEffect.SavedWithoutTempo(song.title)
                }
            )
        }
    }

    // 구간 재생 중에는 BPM과 리듬을 구간이 정한다.
    private fun updateTempo(transform: (MetronomeSettings) -> MetronomeSettings) {
        if (!engine.state.value.sections.isActive) update(transform)
    }

    private fun update(transform: (MetronomeSettings) -> MetronomeSettings) = engine.updateSettings(transform)

    private val MetronomeEngineState.showsPolyrhythm: Boolean
        get() = if (isPlaying) isPolyrhythmPlaying else polyrhythm.isSelected

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
