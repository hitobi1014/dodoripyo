package com.dodoripyo.app.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.core.database.insertSessionParents
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.session
import com.dodoripyo.app.core.database.sessionItem
import com.dodoripyo.app.domain.model.shownNote
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ItemNoteRepositoryTest : DaoTest() {
    private val repository by lazy { ItemNoteRepository(db, Clock.systemUTC()) }

    @Before
    fun insertSession() = runTest {
        db.insertSessionParents()
        db.practiceItemDao().insert(practiceItem("second"))
        db.practiceSessionDao().insert(session())
        db.sessionItemDao().insert(sessionItem())
    }

    private suspend fun notes(item: String = "item") = repository.observeBySession("session").first()[item].orEmpty()

    @Test
    fun notesPileUpNewestFirstAndBlankOnesAreIgnored() = runTest {
        repository.add("item", "sessionItem", " 손목 힘 빼기 ", now = 1)
        repository.add("item", null, "느리게", now = 2)
        repository.add("item", null, "  ", now = 3)
        // 이번 연습에 없는 항목의 메모는 나오지 않는다.
        repository.add("second", null, "다른 항목", now = 4)

        assertEquals(listOf("느리게" to 2L, "손목 힘 빼기" to 1L), notes().map { it.body to it.createdAt })
        assertEquals(emptyList<Any>(), notes("second"))
    }

    @Test
    fun onlyOneNotePerItemIsPinned() = runTest {
        repository.add("item", null, "먼저", now = 1)
        repository.add("item", null, "나중", now = 2)
        val (later, earlier) = notes()

        repository.setPinned(later.id, true, now = 3)
        repository.setPinned(earlier.id, true, now = 4)
        assertEquals(listOf("먼저"), notes().filter { it.isPinned }.map { it.body })
        assertEquals("먼저", notes().shownNote()?.body)

        repository.setPinned(earlier.id, false, now = 5)
        assertEquals("나중", notes().shownNote()?.body)
    }

    @Test
    fun editingKeepsTheTimeItWasWritten() = runTest {
        repository.add("item", null, "느리게", now = 1)
        val id = notes().single().id

        repository.update(id, "더 느리게", now = 9)
        repository.update(id, " ", now = 10)
        assertEquals("더 느리게" to 1L, notes().single().let { it.body to it.createdAt })

        repository.delete(id)
        assertNull(notes().shownNote())
    }

    // 연습 기록을 지워도 항목에 쌓은 메모는 남는다.
    @Test
    fun notesOutliveTheSessionTheyWereWrittenIn() = runTest {
        repository.add("item", "sessionItem", "손목 힘 빼기", now = 1)

        db.sessionItemDao().deleteById("sessionItem")
        db.sessionItemDao().insert(sessionItem("again"))

        assertEquals(listOf("손목 힘 빼기"), notes().map { it.body })
    }
}
