package com.dodoripyo.app.domain.progress

import org.junit.Assert.assertEquals
import org.junit.Test

class StreakCalculatorTest {
    private val calculator = StreakCalculator(clock)

    private fun on(day: Int, minutes: Int = 10, time: String = "08:00") =
        session("2026-03-%02dT%s".format(day, time), minutes = minutes)

    @Test
    fun `기록이 없으면 0일이다`() {
        assertEquals(0, calculator.streak(emptyList()))
    }

    @Test
    fun `오늘 했으면 오늘부터 센다`() {
        assertEquals(3, calculator.streak(listOf(on(10), on(9), on(8), on(6))))
    }

    @Test
    fun `오늘 아직 안 했으면 어제부터 센다`() {
        assertEquals(2, calculator.streak(listOf(on(9), on(8))))
    }

    @Test
    fun `어제도 오늘도 없으면 끊긴다`() {
        assertEquals(0, calculator.streak(listOf(on(8), on(7))))
    }

    @Test
    fun `하루 합계가 기준에 모자라면 세지 않는다`() {
        val short = session("2026-03-10T08:00", seconds = 599)

        assertEquals(1, calculator.streak(listOf(short, on(9))))
        assertEquals(2, calculator.streak(listOf(short, session("2026-03-10T08:30", seconds = 1), on(9))))
        assertEquals(0, calculator.streak(listOf(on(10), on(9)), minMinutes = 11))
    }

    @Test
    fun `자정을 넘긴 세션은 시작한 날만 채운다`() {
        assertEquals(1, calculator.streak(listOf(on(9, minutes = 30, time = "23:50"))))
        assertEquals(0, calculator.streak(listOf(on(8, minutes = 30, time = "23:50"))))
    }
}
