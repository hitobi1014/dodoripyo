package com.dodoripyo.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SongFolderTest {
    @Test
    fun `모두 보이면 새 순서 그대로다`() {
        assertEquals(listOf("c", "a", "b"), mergeOrder(listOf("a", "b", "c"), listOf("c", "a", "b")))
    }

    @Test
    fun `보이지 않는 곡은 제자리에 둔다`() {
        assertEquals(listOf("c", "hidden", "a"), mergeOrder(listOf("a", "hidden", "c"), listOf("c", "a")))
    }

    @Test
    fun `모르는 곡이나 겹친 곡은 무시한다`() {
        assertEquals(listOf("b", "a"), mergeOrder(listOf("a", "b"), listOf("b", "none", "b", "a")))
    }
}
