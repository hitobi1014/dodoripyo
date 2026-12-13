package com.dodoripyo.app.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.routine
import com.dodoripyo.app.core.database.routineItem
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.SessionPhase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionRepositoryTest : DaoTest() {
    private val repository by lazy { SessionRepository(db) }

    @Before
    fun insertRoutine() = runTest {
        db.instrumentDao().insert(instrument())
        db.itemCategoryDao().insert(category())
        db.practiceItemDao().insert(practiceItem())
        db.practiceItemDao().insert(practiceItem("second"))
        db.routineDao().insert(routine())
        db.routineItemDao().insert(routineItem())
        db.routineItemDao().insert(routineItem("r2").copy(itemId = "second", sortOrder = 1))
    }

    private suspend fun active(): ActiveSession = requireNotNull(repository.observeActive().first())

    private suspend fun session(id: String) = requireNotNull(db.practiceSessionDao().observeById(id).first())

    @Test
    fun routineStartCopiesEntriesAndLaterEditsDoNotChangeThem() = runTest {
        repository.start("instrument", "routine", now = 1_000)
        db.routineItemDao().update(routineItem().copy(targets = listOf(99), restSeconds = 5))
        db.routineItemDao().deleteById("r2")

        val entries = active().entries

        assertEquals(listOf("item", "second"), entries.map { it.itemId })
        assertEquals(listOf(3, 3), entries[0].sets.map { it.target })
        assertEquals(30, entries[0].restSeconds)
    }

    @Test
    fun onlyOneSessionIsInProgress() = runTest {
        val first = repository.start("instrument", now = 1_000)

        assertEquals(first, repository.start("instrument", "routine", now = 2_000))
        assertTrue(active().entries.isEmpty())
    }

    @Test
    fun stateSurvivesANewRepositoryAndPausedTimeIsNotCounted() = runTest {
        val id = repository.start("instrument", "routine", now = 1_000)
        repository.pause(now = 11_000)

        // 앱이 종료됐다가 한 시간 뒤에 다시 켜진 상황.
        val restored = SessionRepository(db)
        val clock = requireNotNull(restored.observeActive().first()).clock
        assertEquals(SessionPhase.PAUSED, clock.phase(3_600_000))
        assertEquals(10_000, clock.elapsedMs(3_600_000))

        restored.resume(now = 3_600_000)
        restored.finish(now = 3_605_000)

        assertEquals(15, session(id).activeSeconds)
        assertNull(restored.observeActive().first())
    }

    @Test
    fun checkingASetStartsRestAndMovingAddsItemTime() = runTest {
        repository.start("instrument", "routine", now = 0)
        val sets = active().entries[0].sets

        repository.setDone(sets[0].id, true, now = 10_000)
        assertEquals(40_000L, active().clock.restEndsAt)
        repository.setDone(sets[1].id, true, now = 20_000)
        assertNull(active().clock.restEndsAt)

        repository.moveTo(1, now = 25_000)
        repository.pause(now = 30_000)
        repository.resume(now = 90_000)
        repository.moveTo(0, now = 100_000)
        repository.moveTo(1, now = 107_000)

        assertEquals(listOf(32, 15), active().entries.map { it.activeSeconds })
    }

    @Test
    fun finishDeletesIncompleteSetsAndJudgesRoutineCompletion() = runTest {
        val id = repository.start("instrument", "routine", now = 0)
        repository.setDone(active().entries[0].sets[0].id, true, now = 1_000)
        assertEquals(3, active().incompleteSetCount)

        repository.finish(now = 5_000)

        assertEquals(1, db.setLogDao().getBySession(id).size)
        assertEquals(false, session(id).routineCompleted)
        assertEquals(5, db.sessionItemDao().getBySession(id)[0].activeSeconds)

        val full = repository.start("instrument", "routine", now = 10_000)
        active().entries.flatMap { it.sets }.forEach { repository.setDone(it.id, true, now = 11_000) }
        repository.finish(now = 12_000)

        assertEquals(true, session(full).routineCompleted)
    }

    @Test
    fun freeSessionTimesItemsFromWhenTheyAreAdded() = runTest {
        val id = repository.start("instrument", now = 0)

        repository.addItem("item", now = 60_000)
        repository.addItem("second", now = 70_000)
        repository.finish(now = 90_000)

        assertEquals(listOf(30, 0), db.sessionItemDao().getBySession(id).map { it.activeSeconds })
        assertEquals(90, session(id).activeSeconds)
        assertTrue(PracticeItemRepository(db, CategoryRepository(db)).isTypeLocked("item"))
    }
}
