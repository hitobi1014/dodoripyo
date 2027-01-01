package com.dodoripyo.app.core.backup

import android.content.Context
import android.net.Uri
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.replaceBackupTables
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.AccentColor
import com.dodoripyo.app.domain.model.AppSettings
import com.dodoripyo.app.domain.model.AppTab
import com.dodoripyo.app.domain.model.BpmBasis
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.InstrumentKey
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.NoteNaming
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PolyrhythmLine
import com.dodoripyo.app.domain.model.PracticeAids
import com.dodoripyo.app.domain.model.PracticeReminder
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.TempoTrainer
import com.dodoripyo.app.domain.model.decodeAccents
import com.dodoripyo.app.domain.model.legacyAccents
import com.dodoripyo.app.domain.model.reminderDays
import com.dodoripyo.app.domain.model.reminderTime
import com.dodoripyo.app.domain.progress.LevelIcon
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** [SETTINGS_FAILED]는 기록은 바뀌었고 설정만 쓰지 못한 경우다. */
enum class ImportResult { DONE, SESSION_IN_PROGRESS, FAILED, SETTINGS_FAILED }

/** 백업 파일로 지금 데이터를 바꾼다 (D9). */
class BackupImporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val settingsRepository: SettingsRepository
) {
    suspend fun hasActiveSession(): Boolean = database.activeSessionStateDao().get() != null

    suspend fun read(uri: Uri): ParseResult = withContext(Dispatchers.IO) {
        parseBackup { context.contentResolver.openInputStream(uri) ?: throw IOException("no stream") }
    }

    /** [data]는 [parseBackup]을 통과한 것이어야 한다. 설정은 DB를 바꾼 뒤에만 쓴다. */
    suspend fun restore(data: BackupData): ImportResult = withContext(Dispatchers.IO + NonCancellable) {
        val replaced = runCatching { database.replaceBackupTables(data.tables) }
        when (replaced.getOrNull()) {
            null -> ImportResult.FAILED

            false -> ImportResult.SESSION_IN_PROGRESS

            true -> if (runCatching { restoreSettings(data.settings) }.isSuccess) {
                ImportResult.DONE
            } else {
                ImportResult.SETTINGS_FAILED
            }
        }
    }

    private suspend fun restoreSettings(backup: BackupSettings) {
        val defaults = AppSettings()
        val app = AppSettings(
            defaultInstrumentId = backup.defaultInstrumentId,
            a4Hz = backup.a4Hz,
            noteNaming = enumOr(backup.noteNaming, defaults.noteNaming),
            defaultSound = enumOr(backup.defaultSound, defaults.defaultSound),
            volume = backup.volume,
            accent = enumOr(backup.accentColor, defaults.accent),
            streakMinMinutes = backup.streakMinMinutes,
            lastTab = enumOr(backup.lastTab, defaults.lastTab),
            isMiniMetronomeExpanded = backup.miniMetronomeExpanded,
            homeIcon = LevelIcon.entries.firstOrNull { it.name == backup.homeIcon },
            reminder = with(backup.reminder) { PracticeReminder(on, reminderTime(minuteOfDay), reminderDays(days)) },
            tunerKey = InstrumentKey.entries.firstOrNull { it.name == backup.tunerKey },
            isSessionTunerOn = backup.sessionTunerOn
        )
        val metronome = MetronomeSettings(
            bpm = backup.metronomeBpm,
            beatsPerBar = backup.metronomeBeatsPerBar,
            rhythm = Rhythm.of(backup.metronomeRhythm, backup.metronomeSubdivision),
            accents = decodeAccents(backup.metronomeAccents)
                ?: legacyAccents(backup.metronomeBeatsPerBar, backup.metronomeAccentFirst),
            sound = app.defaultSound,
            volume = app.volume,
            beatUnit = backup.metronomeBeatUnit,
            bpmBasis = enumOr(backup.metronomeBpmBasis, BpmBasis.BEAT)
        ).coerced()
        val aids = PracticeAids(
            countInBars = backup.countInBars,
            trainer = TempoTrainer(
                isOn = backup.tempoTrainerOn,
                startBpm = backup.tempoTrainerStartBpm,
                targetBpm = backup.tempoTrainerTargetBpm,
                step = backup.tempoTrainerStep,
                everyBars = backup.tempoTrainerEveryBars
            ),
            loopSections = backup.sectionLoop
        )
        settingsRepository.restore(app, metronome, backup.metronomeSongId, aids, backup.polyrhythm.toModel())
    }

    private fun BackupPolyrhythm.toModel(): Polyrhythm {
        val defaults = Polyrhythm()
        return Polyrhythm(selected, bpm, upper.toModel(defaults.upper), lower.toModel(defaults.lower))
    }

    private fun BackupPolyrhythmLine.toModel(defaults: PolyrhythmLine) =
        PolyrhythmLine(count, enumOr(sound, defaults.sound), volume, on)

    // 모르는 설정 값은 저장소가 읽을 때처럼 기본값으로 둔다.
    private inline fun <reified T : Enum<T>> enumOr(name: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}
