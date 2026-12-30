package com.dodoripyo.app.feature.books

import com.dodoripyo.app.domain.model.Book
import com.dodoripyo.app.domain.model.BookChapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookFormTest {
    @Test
    fun `제목만 있어도 저장할 수 있다`() {
        val form = BookForm(title = "체르니 30")

        assertTrue(form.isValid)
        assertEquals(0, form.chapters)
        assertFalse(BookForm(title = " ").isValid)
    }

    @Test
    fun `챕터 수는 0부터 최대값까지 받는다`() {
        listOf("0", "30", "$MAX_CHAPTERS").forEach { assertTrue(it, BookForm("책", chapterCount = it).isValid) }
        listOf("-1", "${MAX_CHAPTERS + 1}", "3.5", "열").forEach {
            assertFalse(it, BookForm("책", chapterCount = it).isValid)
        }
    }

    @Test
    fun `교재를 폼으로 바꿨다가 되돌려도 id와 챕터가 남는다`() {
        val book = Book("id", "체르니 30", "체르니", "메모", "piano", listOf(BookChapter("c", 1)), archivedAt = 5)
        val form = BookForm.from(book)

        assertEquals("1", form.chapterCount)
        assertEquals(book, form.toBook(book))
    }

    @Test
    fun `저장된 챕터보다 줄일 때만 안내한다`() {
        fun state(count: String) = BookEditUiState(form = BookForm("책", chapterCount = count), savedChapterCount = 30)

        assertTrue(state("20").isShrinking)
        assertTrue(state("").isShrinking)
        assertFalse(state("30").isShrinking)
        assertFalse(state("없음").isShrinking)
    }
}
