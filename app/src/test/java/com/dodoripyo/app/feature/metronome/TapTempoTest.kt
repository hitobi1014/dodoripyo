package com.dodoripyo.app.feature.metronome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TapTempoTest {
    @Test
    fun `한 번만 누르면 BPM이 없다`() {
        assertNull(TapTempo().tap(1_000))
    }

    @Test
    fun `평균 간격으로 BPM을 계산한다`() {
        val tempo = TapTempo()
        tempo.tap(0)
        tempo.tap(480)
        tempo.tap(1_020)

        assertEquals(120, tempo.tap(1_500))
    }

    @Test
    fun `최근 4번의 탭만 쓴다`() {
        val tempo = TapTempo()
        tempo.tap(0)
        tempo.tap(2_000)
        tempo.tap(2_500)
        tempo.tap(3_000)

        assertEquals(120, tempo.tap(3_500))
    }

    @Test
    fun `오래 쉬면 새로 센다`() {
        val tempo = TapTempo()
        tempo.tap(0)
        tempo.tap(500)

        assertNull(tempo.tap(10_000))
        assertEquals(60, tempo.tap(11_000))
    }

    @Test
    fun `20 BPM 간격은 끊기지 않는다`() {
        val tempo = TapTempo()
        tempo.tap(0)

        assertEquals(20, tempo.tap(3_000))
    }
}
