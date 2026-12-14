package com.dodoripyo.app.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.entity.SessionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** 기록 목록·상세가 쓰는 쿼리. */
@RunWith(AndroidJUnit4::class)
class HistoryDaoTest : DaoTest() {
    private suspend fun insertSession(status: SessionStatus) {
        db.insertSessionParents()
        db.practiceSessionDao().insert(session().copy(status = status))
        db.sessionItemDao().insert(sessionItem())
        db.setLogDao().insert(setLog().copy(id = "second", setIndex = 1, doneAt = 1))
        db.setLogDao().insert(setLog().copy(id = "first", setIndex = 0, doneAt = 1))
        db.setLogDao().insert(setLog().copy(id = "undone", setIndex = 2, doneAt = null))
    }

    @Test
    fun doneQueriesReturnCompletedSetsInOrder() = runTest {
        insertSession(SessionStatus.DONE)

        assertEquals(listOf("first", "second"), db.setLogDao().observeDone().first().map { it.id })
        assertEquals(1, db.sessionItemDao().observeDone().first().size)
    }

    @Test
    fun updateMemoAndDeleteDoneSession() = runTest {
        insertSession(SessionStatus.DONE)
        val dao = db.practiceSessionDao()

        dao.updateMemo("session", "slow", now = 9)
        val saved = requireNotNull(dao.observeById("session").first())
        assertEquals("slow" to 9L, saved.memo to saved.updatedAt)

        dao.deleteDone("session")
        assertNull(dao.observeById("session").first())
        assertTrue(db.sessionItemDao().getBySession("session").isEmpty())
        assertTrue(db.setLogDao().observeBySessionItem("sessionItem").first().isEmpty())
    }

    @Test
    fun inProgressSessionIsNotTouched() = runTest {
        insertSession(SessionStatus.IN_PROGRESS)
        val dao = db.practiceSessionDao()

        dao.updateMemo("session", "slow", now = 9)
        dao.deleteDone("session")

        assertNull(requireNotNull(dao.observeById("session").first()).memo)
        assertTrue(db.setLogDao().observeDone().first().isEmpty())
    }
}
