package com.dodoripyo.app.navigation

import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionPhase
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionBarUiStateTest {
    private val clock = SessionClock(startedAt = 0, itemStartedAt = 0)

    private fun entry(name: String) = SessionEntry(
        id = name,
        itemId = name,
        name = name,
        type = ItemType.REPS,
        restSeconds = 30,
        activeSeconds = 0,
        sets = emptyList()
    )

    private fun session(clock: SessionClock, vararg names: String) =
        ActiveSession("s", "flute", null, clock, names.map(::entry))

    @Test
    fun `연습 중에는 지금 항목과 연습 시간을 보여 준다`() {
        val session = session(clock.copy(currentIndex = 1), "롱톤", "스케일")
        assertEquals(SessionBarUiState("스케일", SessionPhase.PRACTICING, 90), sessionBarUiState(session, 90_500))
    }

    @Test
    fun `휴식 중에는 남은 시간을 올림해 보여 준다`() {
        val session = session(clock.copy(restEndsAt = 100_000), "롱톤")
        assertEquals(SessionBarUiState("롱톤", SessionPhase.RESTING, 10), sessionBarUiState(session, 90_500))
        // 휴식이 끝나면 연습 시간으로 돌아온다.
        assertEquals(SessionBarUiState("롱톤", SessionPhase.PRACTICING, 100), sessionBarUiState(session, 100_000))
    }

    @Test
    fun `일시정지하면 시간이 멈춘다`() {
        val session = session(clock.pause(60_000), "롱톤")
        assertEquals(SessionBarUiState("롱톤", SessionPhase.PAUSED, 60), sessionBarUiState(session, 90_000))
    }

    @Test
    fun `항목을 고르기 전에는 이름이 없고 시간이 가지 않는다`() {
        assertEquals(SessionBarUiState(null, SessionPhase.PRACTICING, 0), sessionBarUiState(session(clock), 90_000))
    }
}
