package com.dodoripyo.app.feature.session

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressDotsTest {
    @Test
    fun `점이 모두 들어가면 처음부터 보여 준다`() {
        assertEquals(0, dotWindowStart(current = 3, total = 4, max = 10))
        assertEquals(0, dotWindowStart(current = 9, total = 10, max = 10))
    }

    @Test
    fun `많으면 지금 항목이 가운데쯤 오게 창을 옮긴다`() {
        assertEquals(0, dotWindowStart(current = 2, total = 20, max = 10))
        assertEquals(5, dotWindowStart(current = 10, total = 20, max = 10))
    }

    @Test
    fun `창은 마지막 항목을 넘지 않는다`() {
        assertEquals(10, dotWindowStart(current = 19, total = 20, max = 10))
    }
}
