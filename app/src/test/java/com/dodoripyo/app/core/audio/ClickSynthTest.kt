package com.dodoripyo.app.core.audio

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClickSynthTest {
    @Test
    fun `길이는 30ms에 해당하는 샘플 수다`() {
        assertEquals(1_440, ClickSynth.createClick(48_000).size)
    }

    @Test
    fun `클리핑 없이 소리가 나고 끝은 거의 0으로 사라진다`() {
        val click = ClickSynth.createClick(48_000)
        val peak = click.maxOf { abs(it.toInt()) }
        assertTrue(peak in 5_000 until Short.MAX_VALUE.toInt())
        assertTrue(abs(click.last().toInt()) < peak / 20)
    }
}
