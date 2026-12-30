package com.dodoripyo.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BookTest {
    private fun book(vararg done: Boolean) = Book(
        chapters = done.mapIndexed { index, isDone ->
            BookChapter("c$index", index + 1, doneAt = if (isDone) 1L else null)
        }
    )

    @Test
    fun `달성률은 끝낸 챕터를 전체 챕터로 나눈 값이다`() {
        assertEquals(0, book(false, false).progressPercent)
        assertEquals(50, book(true, false).progressPercent)
        assertEquals(100, book(true, true).progressPercent)
    }

    @Test
    fun `다 끝내기 전에는 100이 되지 않는다`() {
        val chapters = BooleanArray(300) { it != 299 }

        assertEquals(99, book(*chapters).progressPercent)
    }

    @Test
    fun `챕터가 없으면 달성률도 지금 챕터도 없다`() {
        assertNull(Book(title = "체르니 30").progressPercent)
        assertNull(Book(title = "체르니 30").currentChapter)
    }

    @Test
    fun `지금 챕터는 완료하지 않은 첫 챕터다`() {
        assertEquals(2, book(true, false, true, false).currentChapter?.number)
        assertNull(book(true, true).currentChapter)
    }
}
