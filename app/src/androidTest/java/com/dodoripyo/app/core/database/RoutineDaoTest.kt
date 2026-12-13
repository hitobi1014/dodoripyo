package com.dodoripyo.app.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** routine, routine_item */
@RunWith(AndroidJUnit4::class)
class RoutineDaoTest : DaoTest() {
    private suspend fun insertParents() {
        db.itemCategoryDao().insert(category())
        db.practiceItemDao().insert(practiceItem())
        db.routineDao().insert(routine())
    }

    @Test
    fun routineCrud() = runTest {
        val dao = db.routineDao()
        dao.insert(routine())
        dao.update(routine().copy(favorite = true))
        assertEquals(true, dao.observeActive().first().single().favorite)
        dao.archive("routine", 4)
        assertEquals(emptyList<Any>(), dao.observeActive().first())
        assertEquals(4L, dao.observeById("routine").first()?.archivedAt)
    }

    @Test
    fun routineItemCrud() = runTest {
        insertParents()
        val dao = db.routineItemDao()
        dao.insert(routineItem())
        dao.update(routineItem().copy(targets = listOf(10)))
        assertEquals(listOf(10), dao.observeByRoutine("routine").first().single().targets)
        dao.deleteById("routineItem")
        assertEquals(emptyList<Any>(), dao.observeByRoutine("routine").first())
    }

    @Test
    fun deletingRoutineCascadesToRoutineItems() = runTest {
        insertParents()
        db.routineItemDao().insert(routineItem())
        hardDelete("routine", "routine")
        assertEquals(emptyList<Any>(), db.routineItemDao().observeByRoutine("routine").first())
    }
}
