package com.dodoripyo.app.domain.progress

import org.junit.Assert.assertEquals
import org.junit.Test

class XpCalculatorTest {
    @Test
    fun `기록이 없으면 XP는 0이다`() {
        assertEquals(0, XpCalculator.totalXp(emptyList()))
    }

    @Test
    fun `세션 XP는 다 채운 분에 루틴 완주 보너스 10을 더한다`() {
        assertEquals(0, XpCalculator.sessionXp(59, false))
        assertEquals(1, XpCalculator.sessionXp(60, false))
        assertEquals(58, XpCalculator.sessionXp(48 * 60, true))
    }

    @Test
    fun `전체 XP는 모든 악기의 세션 XP 합이다`() {
        val sessions = listOf(
            session(seconds = 119),
            session(seconds = 119),
            session(minutes = 30, instrumentId = "piano", routineCompleted = true)
        )

        // 세션마다 분으로 내린 뒤 더해야 요약 화면의 XP 합과 같다.
        assertEquals(1 + 1 + 40, XpCalculator.totalXp(sessions))
    }
}
