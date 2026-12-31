package com.dodoripyo.app.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.R
import com.dodoripyo.app.core.audio.ClickPreviewPlayer
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.core.backup.BackupData
import com.dodoripyo.app.core.backup.BackupError
import com.dodoripyo.app.core.backup.BackupExporter
import com.dodoripyo.app.core.backup.BackupImporter
import com.dodoripyo.app.core.backup.ExportResult
import com.dodoripyo.app.core.backup.ImportResult
import com.dodoripyo.app.core.backup.ParseResult
import com.dodoripyo.app.data.repository.HistoryRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.AccentColor
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.NoteNaming
import com.dodoripyo.app.domain.progress.ReminderCalculator
import com.dodoripyo.app.domain.progress.toSessionRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val metronome: MetronomeEngine,
    private val previewPlayer: ClickPreviewPlayer,
    private val exporter: BackupExporter,
    private val importer: BackupImporter,
    private val historyRepository: HistoryRepository,
    private val clock: Clock
) : ViewModel() {
    private val backup = MutableStateFlow(BackupUiState())
    private var pendingImport: BackupData? = null
    private val effectChannel = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        backup,
        ::SettingsUiState
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SettingsUiState())

    /** 첫 사용 안내를 다시 볼 수 있게 한다. */
    fun onGuideReset() {
        viewModelScope.launch {
            settingsRepository.resetGuides()
            effectChannel.send(SettingsEffect.Message(R.string.guide_reset_done))
        }
    }

    fun onAccentChange(accent: AccentColor) = save { settingsRepository.setAccent(accent) }

    fun onA4Step(delta: Int) = save {
        settingsRepository.setA4Hz(settingsRepository.settings.first().a4Hz + delta)
    }

    fun onNamingChange(naming: NoteNaming) = save { settingsRepository.setNoteNaming(naming) }

    fun onStreakMinutesChange(minutes: Int) = save { settingsRepository.setStreakMinMinutes(minutes) }

    fun onMiniMetronomeExpandedChange(isExpanded: Boolean) = save {
        settingsRepository.setMiniMetronomeExpanded(isExpanded)
    }

    /** 처음 켤 때는 자주 연습한 시간대로 채운다. */
    fun onReminderToggle(isOn: Boolean) = save {
        val sessions = historyRepository.observeRecords().first().filterNot { it.isManual }.map { it.toSessionRecord() }
        val suggested = ReminderCalculator(clock).suggestedTime(sessions)
        settingsRepository.updateReminder {
            it.copy(isOn = isOn, time = it.time ?: suggested.takeIf { isOn })
        }
    }

    fun onReminderTimeChange(time: LocalTime) = save { settingsRepository.updateReminder { it.copy(time = time) } }

    fun onReminderDayToggle(day: DayOfWeek) = save { settingsRepository.updateReminder { it.toggled(day) } }

    // 메트로놈 엔진은 자기 값을 다시 저장하므로, 저장소만 바꾸면 옛 값으로 덮어쓴다.
    fun onSoundChange(sound: ClickSound) {
        metronome.updateSettings { it.copy(sound = sound) }
        save { settingsRepository.setDefaultSound(sound) }
        // 기본 메트로놈이 울리는 중이면 다음 박부터 새 소리로 들린다.
        val state = metronome.state.value
        if (!state.isPlaying || state.isPolyrhythmPlaying) previewPlayer.play(sound, state.settings.volume)
    }

    override fun onCleared() = previewPlayer.stop()

    fun onVolumeChange(volume: Float) {
        metronome.updateSettings { it.copy(volume = volume) }
        save { settingsRepository.setVolume(volume) }
    }

    fun onExportClick() {
        if (backup.value.isBusy) return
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
            backup.update { it.copy(isExporting = true) }
            val message = when (exporter.export(uri)) {
                ExportResult.SAVED -> R.string.backup_saved
                ExportResult.SESSION_IN_PROGRESS -> R.string.backup_session_in_progress
                ExportResult.FAILED -> R.string.backup_failed
            }
            backup.update { it.copy(isExporting = false) }
            effectChannel.send(SettingsEffect.Message(message))
        }
    }

    fun onImportClick() {
        if (backup.value.isBusy) return
        viewModelScope.launch {
            effectChannel.send(
                if (importer.hasActiveSession()) {
                    SettingsEffect.Message(R.string.backup_import_session_in_progress)
                } else {
                    SettingsEffect.PickImportFile
                }
            )
        }
    }

    fun onImportFilePicked(uri: Uri) {
        viewModelScope.launch {
            backup.update { it.copy(isReading = true) }
            when (val result = importer.read(uri)) {
                is ParseResult.Valid -> {
                    pendingImport = result.data
                    backup.update { it.copy(isReading = false, confirm = result.data.summary()) }
                }

                is ParseResult.Invalid -> {
                    backup.update { it.copy(isReading = false) }
                    effectChannel.send(SettingsEffect.Message(result.error.messageRes))
                }
            }
        }
    }

    fun onImportCancel() {
        pendingImport = null
        backup.update { it.copy(confirm = null) }
    }

    fun onImportConfirm() {
        val data = pendingImport ?: return
        pendingImport = null
        backup.update { it.copy(confirm = null, isImporting = true) }
        viewModelScope.launch {
            val result = importer.restore(data)
            backup.update { it.copy(isImporting = false) }
            effectChannel.send(
                when (result) {
                    ImportResult.DONE -> {
                        // 엔진이 옛 값을 다시 저장하지 않게 새 값을 넣는다.
                        val restored = settingsRepository.metronome.first()
                        metronome.updateSettings { restored }
                        SettingsEffect.Imported(R.string.backup_imported)
                    }

                    ImportResult.SETTINGS_FAILED -> SettingsEffect.Imported(R.string.backup_settings_failed)

                    ImportResult.SESSION_IN_PROGRESS ->
                        SettingsEffect.Message(R.string.backup_import_session_in_progress)

                    ImportResult.FAILED -> SettingsEffect.Message(R.string.backup_import_failed)
                }
            )
        }
    }

    // 곡과 세션은 화면에 보이는 것만 센다.
    private fun BackupData.summary() = BackupSummary(
        exportedAt = exportedAt,
        sessionCount = tables.practiceSessions.count { it.status == "DONE" },
        songCount = tables.songs.count { it.archivedAt == null }
    )

    private val BackupError.messageRes: Int
        get() = when (this) {
            BackupError.UNREADABLE -> R.string.backup_error_unreadable
            BackupError.INVALID_FORMAT -> R.string.backup_error_format
            BackupError.UNSUPPORTED_VERSION -> R.string.backup_error_version
            BackupError.BROKEN_DATA -> R.string.backup_error_broken
        }

    private fun save(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
