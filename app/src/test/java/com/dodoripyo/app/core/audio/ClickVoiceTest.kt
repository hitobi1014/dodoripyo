package com.dodoripyo.app.core.audio

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClickVoiceTest {
    private val voice = ClickVoice()

    @Test
    fun `울리는 중에 새 소리가 오면 앞 소리가 짧게 줄어든다`() {
        voice.start(ShortArray(1_000) { 10_000 })
        repeat(100) { voice.next() }
        voice.start(ShortArray(1_000))

        val tail = List(200) { voice.next() }

        assertEquals(10_000, tail.first())
        assertTrue(tail.zipWithNext().all { (a, b) -> b <= a && a - b < 100 })
        assertEquals(0, tail.last())
    }

    @Test
    fun `큰 소리가 겹쳐도 범위를 넘지 않는다`() {
        val loud = ShortArray(500) { Short.MIN_VALUE }
        voice.start(loud)
        voice.next()
        voice.start(loud)

        assertTrue(List(200) { voice.next() }.all { abs(it) <= Short.MAX_VALUE })
    }

    @Test
    fun `멈추면 바로 조용하다`() {
        voice.start(ShortArray(100) { 1_000 })
        voice.stop()

        assertEquals(0, voice.next())
    }
}
