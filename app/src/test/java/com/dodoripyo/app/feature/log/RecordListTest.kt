package com.dodoripyo.app.feature.log

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordListTest {
    private fun day(date: Int, count: Int) = RecordDay(
        LocalDate.of(2026, 3, date),
        List(count) { RecordSummary("$date-$it", LocalDate.of(2026, 3, date), "f", 1, emptyList()) }
    )

    // 줄: 머리글(10), 2건, 머리글(8), 1건, 머리글(5), 1건
    private val days = listOf(day(10, 2), day(8, 1), day(5, 1))

    private fun index(date: Int) = startIndexOf(days, LocalDate.of(2026, 3, date))

    @Test
    fun `그 날짜의 머리글에서 시작한다`() {
        assertEquals(0, index(10))
        assertEquals(3, index(8))
        assertEquals(5, index(5))
    }

    @Test
    fun `기록이 없는 날은 그보다 앞선 날, 더 없으면 가장 오래된 날`() {
        assertEquals(3, index(9))
        assertEquals(0, index(20))
        assertEquals(5, index(1))
        assertEquals(0, startIndexOf(emptyList(), LocalDate.of(2026, 3, 1)))
    }
}
