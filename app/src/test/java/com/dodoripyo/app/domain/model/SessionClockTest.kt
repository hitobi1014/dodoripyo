package com.dodoripyo.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionClockTest {
    private val start = SessionClock(startedAt = 1_000, itemStartedAt = 1_000)

    @Test
    fun `경과 시간은 저장한 시각과의 차이다`() {
        assertEquals(60_000, start.elapsedMs(61_000))
        assertEquals(SessionPhase.PRACTICING, start.phase(61_000))
    }

    @Test
    fun `일시정지 중에는 시간이 멈추고 다시 시작하면 뺀다`() {
        val paused = start.pause(11_000)
        assertEquals(SessionPhase.PAUSED, paused.phase(50_000))
        assertEquals(10_000, paused.elapsedMs(50_000))
        assertEquals(10_000, paused.itemElapsedMs(50_000))

        val resumed = paused.resume(41_000)
        assertEquals(15_000, resumed.elapsedMs(46_000))
        assertEquals(15_000, resumed.itemElapsedMs(46_000))
    }

    @Test
    fun `두 번 멈추거나 멈추지 않고 다시 시작해도 값이 같다`() {
        val paused = start.pause(11_000)

        assertEquals(paused, paused.pause(20_000))
        assertEquals(start, start.resume(20_000))
    }

    @Test
    fun `일시정지를 여러 번 해도 합쳐서 뺀다`() {
        val clock = start.pause(2_000).resume(5_000).pause(7_000).resume(17_000)

        assertEquals(13_000, clock.pausedTotalMs)
        assertEquals(7_000, clock.elapsedMs(21_000))
    }

    @Test
    fun `휴식은 끝 시각까지이고 일시정지하면 남은 시간이 유지된다`() {
        val resting = start.startRest(11_000, 30)
        assertEquals(SessionPhase.RESTING, resting.phase(12_000))
        assertEquals(29_000, resting.restRemainingMs(12_000))
        assertEquals(SessionPhase.PRACTICING, resting.phase(41_000))

        val resumed = resting.pause(21_000).resume(121_000)
        assertEquals(20_000, resumed.restRemainingMs(121_000))
    }

    @Test
    fun `휴식 0초는 쉬지 않는다`() {
        assertNull(start.startRest(2_000, 0).restEndsAt)
    }

    @Test
    fun `항목을 옮기면 지난 시간을 돌려주고 휴식을 끝낸다`() {
        val (next, seconds) = start.startRest(2_000, 60).moveTo(1, 11_500)

        assertEquals(10, seconds)
        assertEquals(1, next.currentIndex)
        assertNull(next.restEndsAt)
        // 남은 0.5초는 다음 항목에 붙는다.
        assertEquals(500, next.itemElapsedMs(11_500))
    }

    @Test
    fun `일시정지 중에 옮겨도 멈춘 시간은 세지 않는다`() {
        val (next, seconds) = start.pause(11_000).moveTo(1, 60_000)

        assertEquals(10, seconds)
        assertEquals(5_000, next.resume(70_000).itemElapsedMs(75_000))
    }

    @Test
    fun `같은 항목을 고르면 그대로다`() {
        assertEquals(start to 0, start.moveTo(0, 9_000))
    }

    @Test
    fun `시계가 뒤로 가도 음수가 되지 않는다`() {
        assertEquals(0, start.elapsedMs(0))
        assertEquals(0, start.itemElapsedMs(0))
    }

    @Test
    fun `세트 타이머는 일시정지한 만큼 늦게 끝난다`() {
        val running = start.startRest(1_000, 60).startSetTimer("set", 2_000, 10)
        assertNull(running.restEndsAt)
        assertFalse(running.isSetTimerDone(11_999))
        assertTrue(running.isSetTimerDone(12_000))

        val paused = running.pause(5_000)
        assertFalse(paused.isSetTimerDone(100_000))
        assertEquals(7_000, paused.resume(25_000).setTimerRemainingMs(25_000))
    }

    @Test
    fun `항목을 옮기면 세트 타이머를 끈다`() {
        val (next, _) = start.startSetTimer("set", 2_000, 10).moveTo(1, 3_000)

        assertNull(next.setTimerSetId)
        assertNull(next.setTimerEndsAt)
    }

    @Test
    fun `다른 항목에 다녀온 세트 타이머는 남은 시간부터 이어진다`() {
        val running = start.startSetTimer("set", 2_000, 10)
        val left = running.setTimerRemainingMs(5_000)
        val back = running.moveTo(1, 5_000).first.moveTo(0, 60_000).first

        val resumed = back.startSetTimer("set", 61_000, 10, left)

        assertEquals(7_000, left)
        assertEquals(68_000L, resumed.setTimerEndsAt)
    }

    @Test
    fun `휴식은 쉬는 중에만 늘어난다`() {
        val resting = start.startRest(1_000, 30)

        assertEquals(46_000L, resting.extendRest(2_000, 15).restEndsAt)
        assertEquals(resting, resting.extendRest(31_000, 15))
        assertEquals(start, start.extendRest(2_000, 15))
    }

    @Test
    fun `항목이 없는 세션은 시간이 가지 않는다`() {
        val empty = ActiveSession("s", "i", null, start, emptyList())

        assertEquals(0, empty.elapsedMs(61_000))
    }

    @Test
    fun `연습 시간이 가는 동안에만 진행 중이다`() {
        val entry = SessionEntry("e", "item", "롱톤", ItemType.REPS, 30, 0, emptyList())
        val session = ActiveSession("s", "i", null, start, listOf(entry))

        assertTrue(session.isRunning)
        assertTrue(session.copy(clock = start.startRest(11_000, 30)).isRunning)
        assertFalse(session.copy(clock = start.pause(11_000)).isRunning)
        assertTrue(session.copy(clock = start.pause(11_000).resume(41_000)).isRunning)
        assertFalse(session.copy(entries = emptyList()).isRunning)
    }
}
