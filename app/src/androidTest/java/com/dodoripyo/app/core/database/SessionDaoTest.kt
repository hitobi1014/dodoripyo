package com.dodoripyo.app.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** practice_session, session_item, set_log, achievement, active_session_state */
@RunWith(AndroidJUnit4::class)
class SessionDaoTest : DaoTest() {
    private suspend fun insertSessionTree() {
        db.insertSessionParents()
        db.practiceSessionDao().insert(session())
        db.sessionItemDao().insert(sessionItem())
        db.setLogDao().insert(setLog())
    }

    private suspend fun setLogs() = db.setLogDao().observeBySessionItem("sessionItem").first()

    @Test
    fun practiceSessionCrud() = runTest {
        db.insertSessionParents()
        val dao = db.practiceSessionDao()
        dao.insert(session())
        dao.update(session().copy(activeSeconds = 120))
        assertEquals(120, dao.observeAll().first().single().activeSeconds)
        dao.deleteById("session")
        assertNull(dao.observeById("session").first())
    }

    @Test
    fun sessionItemCrud() = runTest {
        db.insertSessionParents()
        db.practiceSessionDao().insert(session())
        val dao = db.sessionItemDao()
        dao.insert(sessionItem())
        dao.update(sessionItem().copy(metroBpm = 84))
        assertEquals(84, dao.observeBySession("session").first().single().metroBpm)
        dao.deleteById("sessionItem")
        assertEquals(emptyList<Any>(), dao.observeBySession("session").first())
    }

    @Test
    fun setLogCrud() = runTest {
        insertSessionTree()
        val dao = db.setLogDao()
        dao.update(setLog().copy(actual = 3, doneAt = 10))
        assertEquals(3, setLogs().single().actual)
        dao.deleteById("setLog")
        assertEquals(emptyList<Any>(), setLogs())
    }

    @Test
    fun deleteUncompletedSetsKeepsDoneOnes() = runTest {
        insertSessionTree()
        db.setLogDao().insert(setLog("done", index = 1, doneAt = 10))
        db.setLogDao().deleteUncompletedBySession("session")
        assertEquals(listOf("done"), setLogs().map { it.id })
    }

    @Test
    fun deletingSessionCascadesToItemsAndSets() = runTest {
        insertSessionTree()
        db.practiceSessionDao().deleteById("session")
        assertEquals(emptyList<Any>(), db.sessionItemDao().observeBySession("session").first())
        assertEquals(emptyList<Any>(), setLogs())
    }

    @Test
    fun deletingSessionItemCascadesToSets() = runTest {
        insertSessionTree()
        db.sessionItemDao().deleteById("sessionItem")
        assertEquals(emptyList<Any>(), setLogs())
    }

    @Test
    fun achievementInsertAndRead() = runTest {
        db.achievementDao().insert(achievement())
        assertEquals(listOf(achievement()), db.achievementDao().observeAll().first())
    }

    @Test
    fun activeSessionStateKeepsSingleRow() = runTest {
        db.insertSessionParents()
        db.practiceSessionDao().insert(session())
        val dao = db.activeSessionStateDao()
        dao.upsert(activeState())
        dao.upsert(activeState(index = 2))
        assertEquals(activeState(index = 2), dao.observe().first())
        dao.clear()
        assertNull(dao.observe().first())
    }
}
