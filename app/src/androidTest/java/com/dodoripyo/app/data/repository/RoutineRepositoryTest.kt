package com.dodoripyo.app.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.session
import com.dodoripyo.app.core.database.sessionItem
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem
import com.dodoripyo.app.domain.model.Routine
import com.dodoripyo.app.domain.model.RoutineEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoutineRepositoryTest : DaoTest() {
    private val repository by lazy { RoutineRepository(db) }
    private val items by lazy { PracticeItemRepository(db, CategoryRepository(db)) }

    private suspend fun addItem(name: String): PracticeItem {
        val draft = PracticeItem("", "category", name, ItemType.REPS, listOf(5, 3, 2), restSeconds = 20)
        return draft.copy(id = items.save(draft))
    }

    private fun entry(id: String, item: PracticeItem) =
        RoutineEntry(id, item.id, item.name, item.type, item.targets, item.restSeconds)

    private suspend fun routines() = repository.observeRoutines().first()

    @Test
    fun savesOrderTargetsAndRemovals() = runTest {
        db.instrumentDao().insert(instrument())
        db.itemCategoryDao().insert(category())
        val a = addItem("a")
        val b = addItem("b")
        val draft = Routine("", " morning ", "warm", true, "instrument", listOf(entry("e1", a), entry("e2", b)))

        val id = repository.save(draft)
        assertEquals(draft.copy(id = id, name = "morning"), routines().single())

        val changed = entry("e2", b).copy(targets = listOf(9), restSeconds = 5)
        repository.save(routines().single().copy(entries = listOf(changed, entry("e3", a))))
        assertEquals(listOf("e2", "e3"), routines().single().entries.map { it.id })
        assertEquals(listOf(9), routines().single().entries.first().targets)
        assertEquals(5, routines().single().entries.first().restSeconds)
    }

    @Test
    fun changingItemDefaultsDoesNotChangeRoutine() = runTest {
        db.itemCategoryDao().insert(category())
        val item = addItem("a")
        repository.save(Routine("", "r", entries = listOf(entry("e1", item))))
        assertTrue(items.isTypeLocked(item.id))

        items.save(item.copy(targets = listOf(10), restSeconds = 90, type = ItemType.TIME))

        val saved = routines().single().entries.single()
        assertEquals(listOf(5, 3, 2), saved.targets)
        assertEquals(20, saved.restSeconds)
        assertEquals(ItemType.REPS, saved.type)
    }

    @Test
    fun duplicateCopiesEntriesAndArchiveHides() = runTest {
        db.itemCategoryDao().insert(category())
        val id = repository.save(Routine("", "r", "f", true, entries = listOf(entry("e1", addItem("a")))))

        val copyId = requireNotNull(repository.duplicate(id, "copy"))
        val copy = routines().single { it.id == copyId }
        assertEquals("f", copy.folder)
        assertEquals(false, copy.favorite)
        assertEquals(listOf(5, 3, 2), copy.entries.single().targets)

        repository.archive(id)
        assertEquals(listOf(copyId), routines().map { it.id })
        assertEquals(1, db.routineItemDao().observeByRoutine(id).first().size)
    }

    @Test
    fun archivedItemIsMarkedAndAverageUsesFinishedSessions() = runTest {
        db.instrumentDao().insert(instrument())
        db.itemCategoryDao().insert(category())
        val item = addItem("a")
        repository.save(Routine("", "r", entries = listOf(entry("e1", item))))
        listOf(100 to 60, 200 to 120).forEach { (at, seconds) ->
            db.practiceSessionDao().insert(session("s$at").copy(startedAt = at.toLong(), endedAt = at + 1L))
            db.sessionItemDao().insert(
                sessionItem("si$at").copy(sessionId = "s$at", itemId = item.id, activeSeconds = seconds)
            )
        }
        items.archive(item.id)

        val saved = routines().single().entries.single()

        assertTrue(saved.isArchivedItem)
        assertEquals(90, saved.averageSeconds)
    }
}
