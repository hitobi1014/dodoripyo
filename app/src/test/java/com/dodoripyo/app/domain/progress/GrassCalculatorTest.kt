package com.dodoripyo.app.domain.progress

import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class GrassCalculatorTest {
    private val calculator = GrassCalculator(clock)
    private val today = LocalDate.parse("2026-03-10")

    @Test
    fun `잔디 단계는 0, 1-14, 15-29, 30-59, 60분 이상이다`() {
        val levels = listOf(0, 1, 14, 15, 29, 30, 59, 60, 600).map { calculator.level(it) }

        assertEquals(listOf(0, 1, 1, 2, 2, 3, 3, 4, 4), levels)
    }

    @Test
    fun `기록이 없으면 오늘까지의 칸이 모두 0이다`() {
        val days = calculator.days(emptyList(), 3)

        assertEquals(listOf(today.minusDays(2), today.minusDays(1), today), days.map { it.date })
        assertEquals(listOf(0, 0, 0), days.map { it.minutes })
        assertEquals(listOf(0, 0, 0), days.map { it.level })
    }

    @Test
    fun `같은 날의 초를 더한 뒤 분으로 센다`() {
        val sessions = listOf(
            session("2026-03-10T07:00", seconds = 14 * 60 + 30),
            session("2026-03-10T08:00", seconds = 30, instrumentId = "piano")
        )

        val day = calculator.days(sessions, 1).single()

        assertEquals(15, day.minutes)
        assertEquals(2, day.level)
    }

    @Test
    fun `자정을 넘긴 세션은 시작한 날에 센다`() {
        val sessions = listOf(session("2026-03-08T23:50", minutes = 40))

        assertEquals(listOf(40, 0, 0), calculator.days(sessions, 3).map { it.minutes })
    }

    @Test
    fun `날짜는 시계의 시간대를 따른다`() {
        val sessions = listOf(session("2026-03-10T08:00", minutes = 20))
        // 서울 3월 10일 08시는 UTC로 3월 9일 23시다.
        val utc = GrassCalculator(Clock.fixed(clock.instant(), ZoneOffset.UTC))

        assertEquals(listOf(0, 20), calculator.days(sessions, 2).map { it.minutes })
        assertEquals(listOf(20, 0), utc.days(sessions, 2).map { it.minutes })
    }

    @Test
    fun `악기를 고르면 그 악기 기록만 센다`() {
        val sessions = listOf(session(minutes = 20), session(minutes = 50, instrumentId = "piano"))

        assertEquals(70, calculator.days(sessions, 1).single().minutes)
        assertEquals(50, calculator.days(sessions, 1, "piano").single().minutes)
    }
}
