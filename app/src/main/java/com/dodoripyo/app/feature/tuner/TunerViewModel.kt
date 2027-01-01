package com.dodoripyo.app.feature.tuner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.core.audio.NoteMapper
import com.dodoripyo.app.core.audio.ReferenceTonePlayer
import com.dodoripyo.app.core.audio.TunerEngine
import com.dodoripyo.app.data.repository.InstrumentRepository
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
    instrumentRepository: InstrumentRepository
) : ViewModel() {
    private val permission = MutableStateFlow(MicPermission.UNKNOWN)
    private val effectChannel = Channel<TunerEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    private var isVisible = false
    private var hasRequested = false

    private val defaultInstrumentName = combine(
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeDefaultInstrumentId()
    ) { instruments, id -> instruments.firstOrNull { it.id == id }?.name }

    private val reading = combine(
        permission,
        engine.reading,
        engine.failed,
        settingsRepository.settings,
        defaultInstrumentName
    ) { permission, reading, failed, settings, instrumentName ->
        TunerUiState(
            permission = permission,
            micFailed = failed,
            frequency = reading?.frequency,
            note = reading?.let { NoteMapper.map(it.frequency, settings.a4Hz.toDouble()) },
            naming = settings.noteNaming,
            a4Hz = settings.a4Hz,
            selectedKey = settings.tunerKey,
            defaultInstrumentName = instrumentName
        )
    }

    val uiState: StateFlow<TunerUiState> = combine(
        reading,
        reading.map { it.note }.inTuneCounts()
    ) { state, count -> state.copy(inTuneCount = count) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TunerUiState())

    /** 화면이 보이기 시작했다. 처음이면 권한을 묻고, 허용돼 있으면 듣기 시작한다. */
    fun onScreenStart(granted: Boolean, showRationale: Boolean) {
        isVisible = true
        when {
            granted -> {
                permission.value = MicPermission.GRANTED
                engine.start()
            }

            showRationale -> permission.value = MicPermission.DENIED

            !hasRequested -> onRequestPermission()
        }
    }

    fun onScreenStop() {
        isVisible = false
        engine.stop()
        tonePlayer.stop()
    }

    fun onRequestPermission() {
        hasRequested = true
        effectChannel.trySend(TunerEffect.REQUEST_MIC_PERMISSION)
    }

    fun onPermissionResult(granted: Boolean, showRationale: Boolean) {
        permission.value = micPermissionAfterRequest(granted, showRationale)
        if (granted && isVisible) engine.start()
    }

    fun onRetry() {
        if (isVisible && permission.value == MicPermission.GRANTED) engine.start()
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
