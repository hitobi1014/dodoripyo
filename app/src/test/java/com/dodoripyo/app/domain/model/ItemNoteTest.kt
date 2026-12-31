package com.dodoripyo.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ItemNoteTest {
    private val old = ItemNote("old", "느리게", createdAt = 1)
    private val new = ItemNote("new", "손목 힘 빼기", createdAt = 2)

    @Test
    fun `고정한 메모가 없으면 가장 최근 메모를 보여 준다`() {
        assertNull(emptyList<ItemNote>().shownNote())
        assertEquals("new", listOf(old, new).shownNote()?.id)
    }

    @Test
    fun `고정한 메모는 더 최근 메모보다 먼저다`() {
        assertEquals("old", listOf(new, old.copy(isPinned = true)).shownNote()?.id)
    }
}
