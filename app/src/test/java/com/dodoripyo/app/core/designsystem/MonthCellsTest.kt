package com.dodoripyo.app.core.designsystem

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthCellsTest {
    @Test
    fun `첫날은 그 요일 칸에 오고 달마다 칸 수가 같다`() {
        // 2026년 12월 1일은 화요일이라 일요일부터 두 칸이 빈다.
        val december = monthCells(YearMonth.of(2026, 12))
        assertEquals(2, december.indexOf(LocalDate.of(2026, 12, 1)))
        assertEquals(31, december.count { it != null })

        // 2026년 2월 1일은 일요일이다.
        val february = monthCells(YearMonth.of(2026, 2))
        assertEquals(0, february.indexOf(LocalDate.of(2026, 2, 1)))
        assertEquals(december.size, february.size)
    }
}
