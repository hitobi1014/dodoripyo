package com.dodoripyo.app.core.backup

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.achievement
import com.dodoripyo.app.core.database.activeState
import com.dodoripyo.app.core.database.entity.SessionStatus
import com.dodoripyo.app.core.database.insertSessionParents
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.routine
import com.dodoripyo.app.core.database.routineItem
import com.dodoripyo.app.core.database.session
import com.dodoripyo.app.core.database.sessionItem
import com.dodoripyo.app.core.database.setLog
import com.dodoripyo.app.core.database.song
import com.dodoripyo.app.data.repository.SettingsRepository
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupExporterTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val clock = Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC)
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val file = File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
    private val settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { file })
    private val exporter = BackupExporter(context, db, settings, clock)

    @After
    fun close() {
        scope.cancel()
        db.close()
        file.delete()
    }

    private suspend fun insertAll() {
        db.insertSessionParents()
        db.instrumentDao().insert(instrument("archived").copy(archivedAt = 5))
        db.songDao().insert(song())
        db.routineDao().insert(routine())
        db.routineItemDao().insert(routineItem())
        db.practiceSessionDao().insert(session().copy(status = SessionStatus.DONE))
        db.sessionItemDao().insert(sessionItem())
        db.setLogDao().insert(setLog())
        db.achievementDao().insert(achievement())
    }

    @Test
    fun writesEveryTableIncludingArchivedRowsAndSettings() = runBlocking {
        insertAll()
        settings.setA4Hz(442)
        val output = ByteArrayOutputStream()

        assertEquals(ExportResult.SAVED, exporter.write(output))

        val data = BackupJson.read(ByteArrayInputStream(output.toByteArray()))
        with(data.tables) {
            assertEquals(listOf("archived", "instrument"), instruments.map { it.id })
            assertEquals(
                listOf(1, 1, 1, 1, 1, 1, 1, 1, 1),
                listOf(
                    songs, itemCategories, practiceItems, routines, routineItems,
                    practiceSessions, sessionItems, setLogs, achievements
                ).map { it.size }
            )
            assertEquals(listOf(5, 3, 2), practiceItems.single().defaultTargets)
        }
        assertEquals(442, data.settings.a4Hz)
        assertEquals(clock.millis(), data.exportedAt)
        assertEquals(AppDatabase.VERSION, data.dbSchemaVersion)
    }

    @Test
    fun refusesWhileASessionIsInProgress() = runBlocking {
        db.insertSessionParents()
        db.practiceSessionDao().insert(session())
        db.activeSessionStateDao().upsert(activeState())
        val output = ByteArrayOutputStream()

        assertEquals(ExportResult.SESSION_IN_PROGRESS, exporter.write(output))
        assertEquals(0, output.size())
    }
}
