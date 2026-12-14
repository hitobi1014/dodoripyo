package com.dodoripyo.app.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.routine
import com.dodoripyo.app.core.database.routineItem
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.BeatAccent
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.PreviousRecord
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.SavedMetronome
import com.dodoripyo.app.domain.model.SessionPhase
import java.time.Clock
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
    private val repository by lazy { SessionRepository(db, Clock.systemUTC()) }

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
        val restored = SessionRepository(db, Clock.systemUTC())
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

    @Test
    fun setsCanBeAddedRemovedAndActualSurvivesCheck() = runTest {
        repository.start("instrument", "routine", now = 0)
        val entry = active().entries[0]

        repository.addSet(entry.id, now = 1)
        repository.setActual(entry.sets[0].id, 7, now = 2)
        repository.setDone(entry.sets[0].id, true, now = 3)
        repository.removeSet(entry.sets[1].id, now = 4)

        val sets = active().entries[0].sets
        assertEquals(listOf(3, 3), sets.map { it.target })
        assertEquals(listOf(7, 3), sets.map { it.actual })
        assertEquals(listOf(true, false), sets.map { it.isDone })
    }

    @Test
    fun expiredSetTimerIsCheckedAtItsEndAfterRestart() = runTest {
        repository.start("instrument", "routine", now = 0)
        val set = active().entries[0].sets[0]
        repository.startSetTimer(set.id, now = 1_000)

        repository.completeSetTimer(now = 2_000)
        assertEquals(false, active().entries[0].sets[0].isDone)

        // 목표 3초가 지난 뒤 앱을 다시 켠 상황.
        SessionRepository(db, Clock.systemUTC()).completeSetTimer(now = 600_000)

        assertTrue(active().entries[0].sets[0].isDone)
        assertNull(active().clock.setTimerSetId)
        assertEquals(34_000L, active().clock.restEndsAt)
    }

    @Test
    fun reorderKeepsCurrentItemAndMemoIsSaved() = runTest {
        repository.start("instrument", "routine", now = 0)
        val ids = active().entries.map { it.id }

        repository.setMemo(ids[0], " slow ", now = 1)
        repository.reorder(ids.reversed(), now = 2)

        assertEquals(ids.reversed(), active().entries.map { it.id })
        assertEquals(1, active().clock.currentIndex)
        assertEquals("slow", active().entries[1].memo)
    }

    @Test
    fun previousRecordComesFromTheLatestFinishedSessionWithDoneSets() = runTest {
        assertNull(repository.previousRecord("item"))

        repository.start("instrument", "routine", now = 1_000)
        val first = active().entries[0]
        repository.setActual(first.sets[0].id, 5, now = 1_100)
        repository.setDone(first.sets[0].id, true, now = 1_200, bpm = 80)
        repository.setDone(first.sets[1].id, true, now = 1_300, bpm = 84)
        repository.setMemo(first.id, "slow", now = 1_400)
        // 끝나지 않은 세션은 보지 않는다.
        assertNull(repository.previousRecord("item"))
        repository.finish(now = 2_000)

        // 더 최근 세션이어도 세트를 하나도 안 했으면 건너뛴다.
        repository.start("instrument", "routine", now = 3_000)
        repository.finish(now = 4_000)

        assertEquals(PreviousRecord(listOf(5, 3), 84, "slow"), repository.previousRecord("item"))
    }

    @Test
    fun metronomeIsSavedToTheEntryAndTheItem() = runTest {
        repository.start("instrument", "routine", now = 0)
        val entry = active().entries[0]
        assertNull(repository.metronomeSource(entry.id)?.inSession)

        repository.saveMetronome(entry.id, MetronomeSettings(bpm = 96, beatsPerBar = 3, sound = ClickSound.WOOD))

        val source = requireNotNull(repository.metronomeSource(entry.id))
        val accents = listOf(BeatAccent.ACCENT, BeatAccent.NORMAL, BeatAccent.NORMAL)
        val saved = SavedMetronome(96, 3, 1, beatUnit = 4, rhythm = Rhythm.QUARTER, accents = accents)
        assertEquals(saved, source.inSession)
        assertEquals(saved.copy(sound = ClickSound.WOOD), source.last)
    }

    @Test
    fun finishKeepsMemoAndAppearsInTheHistory() = runTest {
        val history = HistoryRepository(db)
        assertTrue(history.observeRecords().first().isEmpty())
        val id = repository.start("instrument", "routine", now = 1_000)
        repository.setDone(active().entries[0].sets[0].id, true, now = 2_000)

        repository.finish(now = 61_000, memo = " good ")

        assertEquals("good", session(id).memo)
        val record = history.observeRecords().first().single()
        assertEquals(60, record.activeSeconds)
        assertEquals(listOf(1, 0), record.items.map { it.doneSetCount })
        assertEquals(listOf(3, 0), record.items.map { it.completedReps })
        assertEquals(1, record.items.count { it.isPracticed })
    }

    @Test
    fun routineChangesAreAppliedOnlyWhenAccepted() = runTest {
        suspend fun routineTargets() = db.routineItemDao().observeByRoutine("routine").first().map { it.targets }
        repository.start("instrument", "routine", now = 0)
        assertNull(repository.routineReview()?.updatedEntries)
        val original = routineTargets()
        repository.addSet(active().entries[0].id, now = 1)

        repository.finish(now = 2)
        assertEquals(original, routineTargets())

        repository.start("instrument", "routine", now = 10)
        repository.addSet(active().entries[0].id, now = 11)
        repository.reorder(active().entries.map { it.id }.reversed(), now = 12)
        repository.finish(now = 13, applyToRoutine = true)

        assertEquals(listOf(original[1], original[0] + original[0].last()), routineTargets())
    }
}
