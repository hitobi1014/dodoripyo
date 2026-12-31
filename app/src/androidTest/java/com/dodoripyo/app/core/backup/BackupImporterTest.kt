package com.dodoripyo.app.core.backup

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.achievement
import com.dodoripyo.app.core.database.activeState
import com.dodoripyo.app.core.database.book
import com.dodoripyo.app.core.database.bookChapter
import com.dodoripyo.app.core.database.entity.BookSectionEntity
import com.dodoripyo.app.core.database.entity.SessionStatus
import com.dodoripyo.app.core.database.insertSessionParents
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.readBackupTables
import com.dodoripyo.app.core.database.replaceBackupTables
import com.dodoripyo.app.core.database.routine
import com.dodoripyo.app.core.database.routineItem
import com.dodoripyo.app.core.database.session
import com.dodoripyo.app.core.database.sessionItem
import com.dodoripyo.app.core.database.setLog
import com.dodoripyo.app.core.database.song
import com.dodoripyo.app.core.database.songFolder
import com.dodoripyo.app.core.database.songFolderItem
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.AccentColor
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.NoteNaming
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PracticeAids
import com.dodoripyo.app.domain.model.PracticeReminder
import com.dodoripyo.app.domain.model.TempoTrainer
import com.dodoripyo.app.domain.progress.LevelIcon
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SECTIONS = """[{"bars":2,"bpm":100,"rhythm":"EIGHTH"}]"""

class BackupImporterTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val clock = Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC)
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val source = Device()
    private val target = Device()

    /** 폰 한 대의 DB와 설정. */
    private inner class Device {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val file = File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
        val settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { file })
        val exporter = BackupExporter(context, db, settings, clock)
        val importer = BackupImporter(context, db, settings)

        suspend fun export(): BackupData {
            val output = ByteArrayOutputStream()
            assertEquals(ExportResult.SAVED, exporter.write(output))
            val parsed = parseBackup { ByteArrayInputStream(output.toByteArray()) }
            return (parsed as ParseResult.Valid).data
        }

        fun close() {
            db.close()
            file.delete()
        }
    }

    @After
    fun close() {
        scope.cancel()
        source.close()
        target.close()
    }

    private suspend fun Device.fill() {
        db.insertSessionParents()
        db.instrumentDao().insert(instrument("archived").copy(archivedAt = 5))
        db.songDao().insert(song().copy(favorite = true, sections = SECTIONS))
        db.songFolderDao().insert(songFolder().copy(memo = "3월"))
        db.songFolderDao().insertItems(listOf(songFolderItem()))
        db.routineDao().insert(routine())
        db.routineItemDao().insert(routineItem())
        db.practiceSessionDao().insert(session().copy(status = SessionStatus.DONE))
        db.bookDao().insert(book())
        db.bookDao().insertChapters(listOf(bookChapter().copy(name = "왼손", doneAt = 7), bookChapter("c2", 2)))
        db.practiceItemDao().insert(practiceItem("bookItem").copy(bookId = "book"))
        db.bookDao().insertSection(BookSectionEntity("section", "book", "롱톤", 0, null, 5))
        db.bookDao().insertChapters(listOf(bookChapter("c3", 1).copy(sectionId = "section")))
        db.practiceItemDao().insert(practiceItem("sectionItem").copy(bookId = "book", sectionId = "section"))
        db.sessionItemDao().insert(sessionItem())
        db.sessionItemDao().insert(sessionItem("bookRow").copy(itemId = "bookItem", chapterId = "chapter"))
        db.setLogDao().insert(setLog().copy(chapterId = "c3"))
        db.achievementDao().insert(achievement())
        settings.saveMetronome(MetronomeSettings(bpm = 96, sound = ClickSound.WOOD, volume = 0.5f))
        settings.savePracticeAids(
            PracticeAids(1, TempoTrainer(isOn = true, startBpm = 70, targetBpm = 100), loopSections = false)
        )
        settings.savePolyrhythm(Polyrhythm(isSelected = true, bpm = 72).withCounts(5, 4))
        settings.setDefaultInstrumentId("instrument")
        settings.setMetronomeSongId("song")
        settings.setA4Hz(442)
        settings.setNoteNaming(NoteNaming.SOLFEGE)
        settings.setAccent(AccentColor.CORAL)
        settings.setStreakMinMinutes(20)
        settings.setHomeIcon(LevelIcon.VIOLIN)
        settings.updateReminder { PracticeReminder(true, LocalTime.of(19, 30), setOf(DayOfWeek.MONDAY)) }
    }

    @Test
    fun exportThenImportKeepsEverything() = runBlocking {
        source.fill()
        val backup = source.export()
        target.db.instrumentDao().insert(instrument("other"))

        assertEquals(ImportResult.DONE, target.importer.restore(backup))

        assertEquals(backup, target.export())
    }

    @Test
    fun failureInTheMiddleKeepsTheOriginalData() = runBlocking {
        source.fill()
        val before = source.db.readBackupTables()
        // 검증을 건너뛰고 거의 끝에 넣는 테이블에서 실패하게 한다.
        val broken = before.copy(setLogs = before.setLogs.map { it.copy(sessionItemId = "missing") })

        assertTrue(runCatching { source.db.replaceBackupTables(broken) }.isFailure)

        assertEquals(before, source.db.readBackupTables())
    }

    @Test
    fun failedImportKeepsSettings() = runBlocking {
        source.fill()
        val backup = source.export()
        val broken = backup.tables.copy(setLogs = backup.tables.setLogs.map { it.copy(sessionItemId = "missing") })

        assertEquals(ImportResult.FAILED, target.importer.restore(backup.copy(tables = broken)))

        assertEquals(440, target.export().settings.a4Hz)
    }

    @Test
    fun refusesWhileASessionIsInProgress() = runBlocking {
        source.fill()
        val backup = source.export()
        target.db.insertSessionParents()
        target.db.practiceSessionDao().insert(session())
        target.db.activeSessionStateDao().upsert(activeState())
        val before = target.db.readBackupTables()

        assertEquals(ImportResult.SESSION_IN_PROGRESS, target.importer.restore(backup))

        assertEquals(before, target.db.readBackupTables())
    }
}
