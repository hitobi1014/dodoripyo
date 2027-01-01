package com.dodoripyo.app.feature.log

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeCelebrationTest {
    private val today = LocalDate.of(2027, 1, 1)
    private val before = HomeSeen(today, todayMinutes = 10, todayLevel = 1, streak = 3)

    @Test
    fun `오늘 연습이 늘면 앞의 단계에서 진해진다`() {
        val now = before.copy(todayMinutes = 40, todayLevel = 2)

        assertEquals(HomeCelebration(grassLevelFrom = 1, streakFrom = null), homeCelebration(before, now))
    }

    @Test
    fun `연속일이 늘면 앞의 숫자에서 굴러간다`() {
        val seen = before.copy(todayMinutes = 0, todayLevel = 0)
        val now = before.copy(streak = 4)

        assertEquals(HomeCelebration(grassLevelFrom = 0, streakFrom = 3), homeCelebration(seen, now))
    }

    @Test
    fun `앱을 새로 열었거나 같은 값으로 다시 오면 움직이지 않는다`() {
        assertNull(homeCelebration(null, before))
        assertNull(homeCelebration(before, before))
    }

    @Test
    fun `다른 날의 기록이 바뀌어 연속일만 달라지면 움직이지 않는다`() {
        assertNull(homeCelebration(before, before.copy(streak = 7)))
    }

    @Test
    fun `자정을 넘기면 어제 본 값과 견주지 않는다`() {
        val tomorrow = before.copy(date = today.plusDays(1), todayMinutes = 5, todayLevel = 1, streak = 4)

        assertEquals(HomeCelebration(grassLevelFrom = 0, streakFrom = 3), homeCelebration(before, tomorrow))
        assertNull(homeCelebration(before, tomorrow.copy(todayMinutes = 0)))
    }
}
