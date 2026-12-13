package com.dodoripyo.app.service

import com.dodoripyo.app.domain.model.SessionClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionNoticeTest {
    private val clock = SessionClock(startedAt = 1_000, itemStartedAt = 1_000).startRest(11_000, 30)

    @Test
    fun `경과 기준 시각은 일시정지를 뺀 만큼이고 휴식 중에만 끝 시각이 있다`() {
        val resumed = clock.pause(21_000).resume(51_000)
        val notice = sessionNotice(resumed, 61_000)

        assertEquals(30_000, notice.elapsedMs)
        assertEquals(31_000, notice.elapsedBase)
        assertEquals(71_000L, notice.restEndsAt)
        assertNull(sessionNotice(resumed, 71_000).restEndsAt)
        assertNull(sessionNotice(clock.pause(21_000), 25_000).restEndsAt)
    }

    @Test
    fun `휴식 끝까지 남은 만큼 기다리고 늦었거나 멈췄으면 울리지 않는다`() {
        assertEquals(29_000L, restAlertDelay(clock, 12_000))
        assertEquals(0L, restAlertDelay(clock, 42_000))
        assertNull(restAlertDelay(clock, 44_000))
        assertNull(restAlertDelay(clock.pause(12_000), 12_000))
        assertNull(restAlertDelay(clock.endRest(), 12_000))
    }
}
