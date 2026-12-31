package com.dodoripyo.app.feature.log

import org.junit.Assert.assertEquals
import org.junit.Test

class ScrollRevealTest {
    private fun shownAfter(vararg offsets: Int) =
        ScrollReveal(threshold = 10).apply { offsets.forEach(::onScroll) }.isShown

    @Test
    fun `읽어 내려가면 숨고 되돌아 올라오면 나온다`() {
        assertEquals(true, shownAfter(0))
        assertEquals(false, shownAfter(0, 5, 20, 100))
        assertEquals(true, shownAfter(0, 100, 85))
        assertEquals(false, shownAfter(0, 100, 85, 96))
    }

    @Test
    fun `손끝이 조금 흔들린 것에는 바뀌지 않는다`() {
        assertEquals(false, shownAfter(0, 100, 92, 97, 91))
        assertEquals(true, shownAfter(0, 100, 85, 93))
    }

    @Test
    fun `천천히 움직여도 쌓인 거리로 바뀐다`() {
        assertEquals(true, shownAfter(0, 100, 96, 92, 88))
    }

    @Test
    fun `맨 위에서는 늘 보인다`() {
        assertEquals(true, shownAfter(0, 15, 9))
    }
}
