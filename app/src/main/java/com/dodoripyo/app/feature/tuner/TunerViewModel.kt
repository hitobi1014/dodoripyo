package com.dodoripyo.app.feature.tuner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.core.audio.NoteMapper
import com.dodoripyo.app.core.audio.ReferenceTonePlayer
import com.dodoripyo.app.core.audio.TunerEngine
import com.dodoripyo.app.core.audio.inTuneCounts
import com.dodoripyo.app.core.designsystem.MicPermission
import com.dodoripyo.app.core.designsystem.PitchReading
import com.dodoripyo.app.core.designsystem.micPermissionAfterRequest
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.InstrumentKey
import com.dodoripyo.app.domain.model.NoteNaming
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class TunerViewModel @Inject constructor(
    private val engine: TunerEngine,
    private val tonePlayer: ReferenceTonePlayer,
    private val settingsRepository: SettingsRepository,
    instrumentRepository: InstrumentRepository,
    sessionRepository: SessionRepository
) : ViewModel() {
    private val permission = MutableStateFlow(MicPermission.UNKNOWN)
    private val effectChannel = Channel<TunerEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    private var isVisible = false
    private var hasRequested = false

    private val practicingId = sessionRepository.observeActive().map { it?.instrumentId }.distinctUntilChanged()

    // 연습 중이면 그 악기, 아니면 기본 악기.
    private val instrument = combine(
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeArchivedInstruments(),
        instrumentRepository.observeDefaultInstrumentId(),
        practicingId
    ) { active, archived, defaultId, practicing ->
        val id = practicing ?: defaultId
        (active + archived).firstOrNull { it.id == id }
    }

    private val reading = combine(
        permission,
        engine.reading,
        engine.failed,
        settingsRepository.settings,
        instrument
    ) { permission, reading, failed, settings, instrument ->
        TunerUiState(
            permission = permission,
            micFailed = failed,
            pitch = PitchReading(
                frequency = reading?.frequency,
                note = reading?.let { NoteMapper.map(it.frequency, settings.a4Hz.toDouble()) },
                naming = settings.noteNaming
            ),
            a4Hz = settings.a4Hz,
            selectedKey = settings.tunerKey,
            instrument = instrument
        )
    }

    val uiState: StateFlow<TunerUiState> = combine(
        reading,
        reading.map { it.pitch.note }.inTuneCounts()
    ) { state, count -> state.copy(pitch = state.pitch.copy(inTuneCount = count)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TunerUiState())

    /** 화면이 보이기 시작했다. 처음이면 권한을 묻고, 허용돼 있으면 듣기 시작한다. */
    fun onScreenStart(granted: Boolean, showRationale: Boolean) {
        isVisible = true
        when {
            granted -> {
                permission.value = MicPermission.GRANTED
                engine.start(this)
            }

            showRationale -> permission.value = MicPermission.DENIED

            !hasRequested -> onRequestPermission()
        }
    }

    fun onScreenStop() {
        isVisible = false
        engine.stop(this)
        tonePlayer.stop()
    }

    fun onRequestPermission() {
        hasRequested = true
        effectChannel.trySend(TunerEffect.REQUEST_MIC_PERMISSION)
    }

    fun onPermissionResult(granted: Boolean, showRationale: Boolean) {
        permission.value = micPermissionAfterRequest(granted, showRationale)
        if (granted && isVisible) engine.start(this)
    }

    fun onRetry() {
        if (isVisible && permission.value == MicPermission.GRANTED) engine.start(this)
    }

    fun onPlayReference() {
        viewModelScope.launch { tonePlayer.play(settingsRepository.settings.first().a4Hz) }
    }

    fun onNamingChange(naming: NoteNaming) {
        viewModelScope.launch { settingsRepository.setNoteNaming(naming) }
    }

    fun onKeyChange(key: InstrumentKey) {
        viewModelScope.launch { settingsRepository.setTunerKey(key) }
    }

    fun onA4Step(delta: Int) {
        viewModelScope.launch {
            settingsRepository.setA4Hz(settingsRepository.settings.first().a4Hz + delta)
        }
    }

    override fun onCleared() {
        onScreenStop()
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
