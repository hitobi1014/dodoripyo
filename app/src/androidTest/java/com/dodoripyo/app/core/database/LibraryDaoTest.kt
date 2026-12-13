package com.dodoripyo.app.core.database

import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** instrument, song, item_category, practice_item */
@RunWith(AndroidJUnit4::class)
class LibraryDaoTest : DaoTest() {
    @Test
    fun instrumentCrud() = runTest {
        val dao = db.instrumentDao()
        dao.observeActive().test {
            assertEquals(emptyList<Any>(), awaitItem())
            dao.insert(instrument())
            assertEquals(listOf(instrument()), awaitItem())
            val renamed = instrument().copy(name = "클라리넷", updatedAt = 2)
            dao.update(renamed)
            assertEquals(listOf(renamed), awaitItem())
            dao.archive("instrument", 3)
            assertEquals(emptyList<Any>(), awaitItem())
        }
        // 보관해도 행은 남는다.
        assertEquals(3L, dao.observeById("instrument").first()?.archivedAt)
    }

    @Test
    fun songCrud() = runTest {
        val dao = db.songDao()
        dao.insert(song())
        assertEquals(song(), dao.observeById("song").first())
        dao.update(song().copy(bpm = 100))
        assertEquals(100, dao.observeActive().first().single().bpm)
        dao.archive("song", 5)
        assertEquals(emptyList<Any>(), dao.observeActive().first())
        assertEquals(5L, dao.observeById("song").first()?.updatedAt)
    }

    @Test
    fun itemCategoryCrud() = runTest {
        val dao = db.itemCategoryDao()
        dao.insert(category())
        dao.update(category().copy(name = "스케일"))
        assertEquals("스케일", dao.observeAll().first().single().name)
        dao.deleteById("category")
        assertNull(dao.observeById("category").first())
    }

    @Test
    fun practiceItemCrudKeepsTargetList() = runTest {
        db.itemCategoryDao().insert(category())
        val dao = db.practiceItemDao()
        dao.insert(practiceItem())
        assertEquals(listOf(5, 3, 2), dao.observeById("item").first()?.defaultTargets)
        dao.update(practiceItem().copy(name = "스케일"))
        assertEquals("스케일", dao.observeByCategory("category").first().single().name)
        dao.archive("item", 9)
        assertEquals(emptyList<Any>(), dao.observeActive().first())
        assertEquals(9L, dao.observeById("item").first()?.archivedAt)
    }

    @Test
    fun practiceItemSongIdIsUnique() = runTest {
        db.itemCategoryDao().insert(category())
        db.songDao().insert(song())
        db.practiceItemDao().insert(practiceItem("a", songId = "song"))
        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { db.practiceItemDao().insert(practiceItem("b", songId = "song")) }
        }
    }

    @Test
    fun practiceItemRequiresExistingCategory() = runTest {
        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { db.practiceItemDao().insert(practiceItem()) }
        }
    }
}
