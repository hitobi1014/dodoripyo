package com.dodoripyo.app.core.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.readBackupTables
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PolyrhythmLine
import com.dodoripyo.app.domain.model.PracticeReminder
import com.dodoripyo.app.domain.model.encodeAccents
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.io.OutputStream
import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

enum class ExportResult { SAVED, SESSION_IN_PROGRESS, FAILED }

/** 모든 기록과 설정을 사용자가 고른 JSON 파일로 내보낸다 (D9). */
class BackupExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock
) {
    fun defaultFileName(): String = backupFileName(LocalDateTime.now(clock))

    /** 진행 중인 연습은 반쯤 된 기록이라 끝낸 뒤에 내보낸다. */
    suspend fun hasActiveSession(): Boolean = database.activeSessionStateDao().get() != null

    // 화면을 벗어나도 반쯤 쓴 파일이 남지 않게 끝까지 쓴다.
    suspend fun export(uri: Uri): ExportResult = withContext(Dispatchers.IO + NonCancellable) {
        val result = runCatching {
            val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("no stream")
            output.use { write(it) }
        }.getOrDefault(ExportResult.FAILED)
        // 저장하지 못했으면 저장 창이 만든 빈 파일을 치운다.
        if (result != ExportResult.SAVED) runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
        result
    }

    suspend fun write(output: OutputStream): ExportResult {
        val data = snapshot() ?: return ExportResult.SESSION_IN_PROGRESS
        output.buffered().also { BackupJson.write(data, it) }.flush()
        return ExportResult.SAVED
    }

    private suspend fun snapshot(): BackupData? {
        val tables = database.readBackupTables()
        if (tables.activeSessionStates.isNotEmpty()) return null
        val app = settingsRepository.settings.first()
        val metronome = settingsRepository.metronome.first()
        val aids = settingsRepository.practiceAids.first()
        return BackupData(
            formatVersion = BackupData.FORMAT_VERSION,
            appVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
            exportedAt = clock.millis(),
            dbSchemaVersion = AppDatabase.VERSION,
            tables = tables,
            settings = BackupSettings(
                defaultInstrumentId = app.defaultInstrumentId,
                a4Hz = app.a4Hz,
                noteNaming = app.noteNaming.name,
                defaultSound = app.defaultSound.name,
                volume = app.volume,
                accentColor = app.accent.name,
                streakMinMinutes = app.streakMinMinutes,
                lastTab = app.lastTab.name,
                metronomeBpm = metronome.bpm,
                metronomeBeatsPerBar = metronome.beatsPerBar,
                metronomeSubdivision = metronome.subdivision,
                metronomeAccentFirst = metronome.accentFirst,
                metronomeBeatUnit = metronome.beatUnit,
                metronomeBpmBasis = metronome.bpmBasis.name,
                metronomeSongId = settingsRepository.metronomeSongId.first(),
                metronomeRhythm = metronome.rhythm.name,
                metronomeAccents = encodeAccents(metronome.resolvedAccents()),
                countInBars = aids.countInBars,
                tempoTrainerOn = aids.trainer.isOn,
                tempoTrainerStartBpm = aids.trainer.startBpm,
                tempoTrainerTargetBpm = aids.trainer.targetBpm,
                tempoTrainerStep = aids.trainer.step,
                tempoTrainerEveryBars = aids.trainer.everyBars,
                miniMetronomeExpanded = app.isMiniMetronomeExpanded,
                sectionLoop = aids.loopSections,
                polyrhythm = settingsRepository.polyrhythm.first().toBackup(),
                homeIcon = app.homeIcon?.name,
                tunerKey = app.tunerKey?.name,
                sessionTunerOn = app.isSessionTunerOn,
                reminder = app.reminder.toBackup()
            )
        )
    }
}

private fun PracticeReminder.toBackup() = BackupReminder(
    on = isOn,
    minuteOfDay = time?.let { it.toSecondOfDay() / 60 },
    days = days.map { it.value }.sorted()
)

private fun Polyrhythm.toBackup() =
    BackupPolyrhythm(selected = isSelected, bpm = bpm, upper = upper.toBackup(), lower = lower.toBackup())

private fun PolyrhythmLine.toBackup() =
    BackupPolyrhythmLine(count = count, sound = sound.name, volume = volume, on = isOn)

/** 예: dodoripyo-backup-20261214-0930.json */
fun backupFileName(now: LocalDateTime): String =
    "dodoripyo-backup-${now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"))}.json"
