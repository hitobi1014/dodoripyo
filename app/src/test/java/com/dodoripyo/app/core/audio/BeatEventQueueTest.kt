package com.dodoripyo.app.core.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class BeatEventQueueTest {
    @Test
    fun `재생 위치가 박 시작 프레임에 닿아야 그 박이 된다`() {
        val queue = BeatEventQueue()
        queue.offer(0, 0)
        queue.offer(24_000, 1)

        assertEquals(BeatEventQueue.NONE, queue.beatAt(-1))
        assertEquals(0, queue.beatAt(23_999))
        assertEquals(1, queue.beatAt(24_000))
    }

    @Test
    fun `읽기가 용량보다 밀려도 최신 박을 돌려준다`() {
        val queue = BeatEventQueue(capacity = 4)
        repeat(10) { queue.offer(it * 100L, it % 4) }

        assertEquals(1, queue.beatAt(10_000))
    }
}
