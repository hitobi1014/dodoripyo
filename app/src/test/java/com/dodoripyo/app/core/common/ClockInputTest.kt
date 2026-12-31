package com.dodoripyo.app.core.common

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClockInputTest {
    @Test
    fun `숫자만 쳐도 콜론이 붙고 네 자리까지만 받는다`() {
        assertEquals(
            listOf("", "7", "11", "7:30", "11:30"),
            listOf("", "7", "11", "730", "1:130").map(::formatClockInput)
        )
        assertEquals("19:30", formatClockInput("19:305"))
    }

    @Test
    fun `12시간제로 적으면 고른 오전과 오후를 따른다`() {
        assertEquals(LocalTime.of(7, 30), parseClockInput("7:30", isPm = false))
        assertEquals(LocalTime.of(19, 30), parseClockInput("7:30", isPm = true))
        assertEquals(LocalTime.of(0, 5), parseClockInput("12:05", isPm = false))
        assertEquals(LocalTime.of(12, 5), parseClockInput("12:05", isPm = true))
        assertEquals(LocalTime.of(19, 0), parseClockInput("7", isPm = true))
    }

    @Test
    fun `24시간제로 적으면 오전과 오후를 저절로 정한다`() {
        assertEquals(LocalTime.of(19, 30), parseClockInput("19:30", isPm = false))
        assertEquals(LocalTime.of(0, 10), parseClockInput("0:10", isPm = true))
    }

    @Test
    fun `없는 시각은 받지 않는다`() {
        listOf("", "24:00", "7:60", "73").forEach { assertNull(it, parseClockInput(it, isPm = false)) }
    }

    @Test
    fun `처음 보인 글자를 그대로 두면 같은 시각이다`() {
        listOf(LocalTime.MIDNIGHT, LocalTime.NOON, LocalTime.of(9, 5), LocalTime.of(23, 59)).forEach {
            assertEquals(it, parseClockInput(it.toClockInput(), isPm = it.hour >= 12))
        }
    }
}
