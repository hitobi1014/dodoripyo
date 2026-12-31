package com.dodoripyo.app.feature.log

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordCalendarTest {
    private val march = YearMonth.of(2026, 3)

    private fun record(day: LocalDate, instrumentId: String, minutes: Int) = RecordSummary(
        id = "$day-$instrumentId-$minutes",
        date = day,
        instrumentName = "이름-$instrumentId",
        minutes = minutes,
        itemNames = emptyList(),
        instrumentId = instrumentId
    )

    private val records = listOf(
        record(march.atDay(10), "piano", 20),
        record(march.atDay(10), "trumpet", 30),
        record(march.atDay(10), "piano", 25),
        record(march.atDay(4), "trumpet", 10),
        record(LocalDate.of(2026, 2, 28), "piano", 60)
    )

    @Test
    fun `첫 칸은 일요일이고 마지막 주까지 일곱 칸으로 채운다`() {
        // 2026년 4월 1일은 수요일이다.
        val weeks = recordMonth(YearMonth.of(2026, 4), emptyList(), null).weeks
        assertEquals(listOf(null, null, null, 1, 2, 3, 4), weeks.first().map { it?.dayOfMonth })
        assertEquals(listOf(26, 27, 28, 29, 30, null, null), weeks.last().map { it?.dayOfMonth })
        assertTrue(weeks.all { it.size == 7 })
    }

    @Test
    fun `일요일에 시작하는 달은 빈 칸 없이 시작한다`() {
        assertEquals(march.atDay(1), recordMonth(march, emptyList(), null).weeks.first().first())
    }

    @Test
    fun `같은 날 같은 악기는 합치고 오래 연습한 순서로 놓는다`() {
        val month = recordMonth(march, records, null)
        assertEquals(
            listOf("piano" to 45, "trumpet" to 30),
            month.days[march.atDay(10)]?.map {
                it.instrumentId to
                    it.minutes
            }
        )
        assertEquals(2, month.practicedDays)
        assertEquals(85, month.minutes)
    }

    @Test
    fun `악기를 고르면 날짜 칸만 거르고 합계는 모두 남긴다`() {
        val month = recordMonth(march, records, "piano")
        assertEquals(setOf(march.atDay(10)), month.days.keys)
        assertEquals(45, month.minutes)
        assertEquals(listOf("piano" to 45, "trumpet" to 40), month.totals.map { it.instrumentId to it.minutes })
    }

    @Test
    fun `이번 달은 오늘을, 지난 달은 마지막으로 연습한 날을 고른다`() {
        val today = march.atDay(18)
        val dates = records.map { it.date }
        assertEquals(today, dayToSelect(march, today, dates))
        assertEquals(LocalDate.of(2026, 2, 28), dayToSelect(YearMonth.of(2026, 2), today, dates))
        assertNull(dayToSelect(YearMonth.of(2026, 1), today, dates))
    }
}
