package com.dodoripyo.app.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.R
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.core.backup.BackupExporter
import com.dodoripyo.app.core.backup.ExportResult
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.AccentColor
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.NoteNaming
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val instrumentRepository: InstrumentRepository,
    private val settingsRepository: SettingsRepository,
    private val metronome: MetronomeEngine,
    private val exporter: BackupExporter
) : ViewModel() {
    private val isExporting = MutableStateFlow(false)
    private val effectChannel = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeDefaultInstrumentId(),
        settingsRepository.settings,
        isExporting,
        ::SettingsUiState
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SettingsUiState())

    fun onDefaultInstrumentChange(id: String) = save { instrumentRepository.setDefault(id) }

    fun onAccentChange(accent: AccentColor) = save { settingsRepository.setAccent(accent) }

    fun onA4Step(delta: Int) = save {
        settingsRepository.setA4Hz(settingsRepository.settings.first().a4Hz + delta)
    }

    fun onNamingChange(naming: NoteNaming) = save { settingsRepository.setNoteNaming(naming) }

    fun onStreakMinutesChange(minutes: Int) = save { settingsRepository.setStreakMinMinutes(minutes) }

    // 메트로놈 엔진은 자기 값을 다시 저장하므로, 저장소만 바꾸면 옛 값으로 덮어쓴다.
    fun onSoundChange(sound: ClickSound) {
        metronome.updateSettings { it.copy(sound = sound) }
        save { settingsRepository.setDefaultSound(sound) }
    }

    fun onVolumeChange(volume: Float) {
        metronome.updateSettings { it.copy(volume = volume) }
        save { settingsRepository.setVolume(volume) }
    }

    fun onExportClick() {
        if (isExporting.value) return
        viewModelScope.launch {
            effectChannel.send(
                if (exporter.hasActiveSession()) {
                    SettingsEffect.Message(R.string.backup_session_in_progress)
                } else {
                    SettingsEffect.PickBackupFile(exporter.defaultFileName())
                }
            )
        }
    }

    fun onBackupFilePicked(uri: Uri) {
        viewModelScope.launch {
            isExporting.value = true
            val message = when (exporter.export(uri)) {
                ExportResult.SAVED -> R.string.backup_saved
                ExportResult.SESSION_IN_PROGRESS -> R.string.backup_session_in_progress
                ExportResult.FAILED -> R.string.backup_failed
            }
            isExporting.value = false
            effectChannel.send(SettingsEffect.Message(message))
        }
    }

    private fun save(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
