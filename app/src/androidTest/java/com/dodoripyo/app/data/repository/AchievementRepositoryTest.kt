package com.dodoripyo.app.data.repository

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.createEmptySettings
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.song
import com.dodoripyo.app.domain.progress.Achievement
import com.dodoripyo.app.domain.progress.AchievementStats
import com.dodoripyo.app.domain.progress.AchievementType
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class AchievementRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val repository = AchievementRepository(db)
    private val sessions = SessionRepository(db, Clock.systemUTC(), createEmptySettings())

    @After
    fun close() = db.close()

    @Test
    fun songTargetIsAwardedOnceFromFinishedSets() = runTest {
        db.instrumentDao().insert(instrument())
        db.itemCategoryDao().insert(category())
        db.songDao().insert(song().copy(targetBpm = 100))
        db.practiceItemDao().insert(practiceItem(songId = "song"))
        val expected = Achievement(AchievementType.SONG_TARGET_BPM, "song")

        suspend fun practice(bpm: Int, at: Long) {
            sessions.start("instrument", now = at)
            sessions.addItem("item", now = at)
            val set = requireNotNull(sessions.observeActive().first()).entries[0].sets[0]
            sessions.setDone(set.id, true, now = at + 1, bpm = bpm)
            sessions.finish(now = at + 2)
        }

        practice(99, at = 0)
        assertEquals(emptyList<Achievement>(), repository.award(AchievementStats(), now = 10))
        practice(100, at = 20)
        assertEquals(listOf(expected), repository.award(AchievementStats(), now = 30))
        assertEquals(emptyList<Achievement>(), repository.award(AchievementStats(), now = 40))
        assertEquals(listOf(expected), repository.observeEarned().first())
    }
}
