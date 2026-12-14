package com.dodoripyo.app.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.domain.model.DoneSet
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.ManualEntry
import com.dodoripyo.app.domain.model.ManualItem
import com.dodoripyo.app.domain.progress.AchievementType
import com.dodoripyo.app.domain.progress.ManualEntryError
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualEntrySaveTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val clock = Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC)
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val file = File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
    private val settings = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { file })
    private val history = HistoryRepository(db)
    private val useCase = SaveSessionUseCase(
        SessionRepository(db, clock),
        history,
        AchievementRepository(db),
        InstrumentRepository(db.instrumentDao(), settings),
        settings,
        clock
    )

    @After
    fun close() {
        scope.cancel()
        db.close()
        file.delete()
    }

    private fun entry(minutes: Int) = ManualEntry(
        instrumentId = "instrument",
        startedAt = Instant.parse("2026-03-09T09:00:00Z").toEpochMilli(),
        minutes = minutes,
        items = listOf(ManualItem("item", ItemType.REPS, listOf(DoneSet(5, 80)))),
        memo = "lesson"
    )

    @Test
    fun savesAsManualAndBlocksOverTheDailyLimit() = runBlocking {
        db.instrumentDao().insert(instrument())
        db.itemCategoryDao().insert(category())
        db.practiceItemDao().insert(practiceItem())

        val saved = useCase.saveManual(entry(30)) as ManualSaveResult.Saved

        assertEquals(30, saved.result.gainedXp)
        assertEquals(listOf(AchievementType.FIRST_SESSION), saved.result.newAchievements.map { it.type })
        val record = history.observeRecords().first().single()
        assertTrue(record.isManual)
        assertEquals(listOf(DoneSet(5, 80)), record.items.single().sets)
        assertEquals(
            ManualSaveResult.Rejected(ManualEntryError.DAILY_LIMIT, 30),
            useCase.saveManual(entry(571))
        )
        assertEquals(1, history.observeRecords().first().size)
    }
}
