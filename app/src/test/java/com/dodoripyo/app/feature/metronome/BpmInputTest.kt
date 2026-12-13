package com.dodoripyo.app.feature.metronome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BpmInputTest {
    @Test
    fun `범위 안의 숫자만 BPM으로 받는다`() {
        assertEquals(80, parseBpm("80"))
        assertEquals(20, parseBpm("20"))
        assertEquals(300, parseBpm("300"))
        assertNull(parseBpm("19"))
        assertNull(parseBpm("301"))
        assertNull(parseBpm(""))
    }
}
