package com.dodoripyo.app.core.database

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {
    private val converters = Converters()

    @Test
    fun `목록은 JSON 문자열로 저장하고 다시 읽는다`() {
        assertEquals("[5,3,2]", converters.fromIntList(listOf(5, 3, 2)))
        assertEquals(listOf(5, 3, 2), converters.toIntList("[5,3,2]"))
    }

    @Test
    fun `빈 목록도 왕복한다`() {
        assertEquals(emptyList<Int>(), converters.toIntList(converters.fromIntList(emptyList())))
    }
}
