package com.dodoripyo.app.domain.progress

import com.dodoripyo.app.domain.model.ItemType
import org.junit.Assert.assertEquals
import org.junit.Test

class XpCalculatorTest {
    @Test
    fun `기록이 없으면 XP는 0이다`() {
        assertEquals(0, XpCalculator.totalXp(emptyList()))
        assertEquals(0, XpCalculator.instrumentXp(emptyList(), "flute"))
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

    @Test
    fun `악기 XP는 항목 분에 완료 회수와 무게를 곱해 더한다`() {
        val sessions = listOf(
            session(
                minutes = 60,
                routineCompleted = true,
                items = listOf(item(seconds = 310, completed = 10, xpPerRep = 3), item(seconds = 59, completed = 2))
            ),
            session(instrumentId = "piano", items = listOf(item(seconds = 600, completed = 100)))
        )

        // 세션 시간과 완주 보너스는 악기 XP에 넣지 않는다.
        assertEquals(5 + 30 + 2, XpCalculator.instrumentXp(sessions, "flute"))
    }

    @Test
    fun `시간형 항목은 완료한 초를 회수로 다시 세지 않는다`() {
        val time = item(ItemType.TIME, seconds = 600, completed = 600, xpPerRep = 5)

        assertEquals(10, XpCalculator.instrumentXp(listOf(session(items = listOf(time))), "flute"))
    }
}
