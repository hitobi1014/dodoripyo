package com.dodoripyo.app.domain.progress

import com.dodoripyo.app.domain.model.PracticeReminder
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderCalculatorTest {
    private val zone = ZoneId.of("Asia/Seoul")
    private val everyDay = PracticeReminder(isOn = true, time = LocalTime.of(20, 0))

    // 2026-03-10은 화요일이다.
    private fun at(day: Int, hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 3, day, hour, minute)

    private fun millis(time: LocalDateTime) = time.atZone(zone).toInstant().toEpochMilli()

    private fun calculator(now: LocalDateTime) = ReminderCalculator(Clock.fixed(now.atZone(zone).toInstant(), zone))

    private fun practice(day: Int, minutes: Int = 30, hour: Int = 19) =
        SessionRecord("i", millis(at(day, hour)), minutes * 60, routineCompleted = false)

    private fun message(
        vararg sessions: SessionRecord,
        now: LocalDateTime = at(10, 20),
        reminder: PracticeReminder = everyDay,
        usage: ReminderUsage = ReminderUsage()
    ) = calculator(now).message(reminder, usage, sessions.toList(), streakMinMinutes = 10)

    private fun opened(day: Int, sent: Int? = null) =
        ReminderUsage(millis(at(day, 12)), sent?.let { millis(at(it, 20)) })

    @Test
    fun `다음 알림은 오늘 시각이 지났으면 고른 다음 요일이다`() {
        val now = calculator(at(10, 19))
        assertEquals(millis(at(10, 20)), now.nextAt(everyDay, ReminderUsage()))

        val onlyTuesday = everyDay.copy(days = setOf(DayOfWeek.TUESDAY))
        assertEquals(millis(at(17, 20)), calculator(at(10, 20)).nextAt(onlyTuesday, ReminderUsage()))
    }

    @Test
    fun `꺼져 있거나 30일 동안 열지 않으면 예약하지 않는다`() {
        assertNull(calculator(at(10, 19)).nextAt(everyDay.copy(isOn = false), ReminderUsage()))
        assertNull(calculator(at(31, 19)).nextAt(everyDay, opened(1)))
        assertEquals(millis(at(30, 20)), calculator(at(30, 19)).nextAt(everyDay, opened(1)))
    }

    @Test
    fun `오늘 연습했으면 보내지 않는다`() {
        assertNull(message(practice(10, minutes = 1)))
        assertEquals(ReminderMessage.Daily, message(practice(9)))
    }

    @Test
    fun `상황에 맞는 말을 고른다`() {
        assertEquals(ReminderMessage.Daily, message())
        assertEquals(ReminderMessage.Daily, message(practice(7)))
        assertEquals(ReminderMessage.Rest, message(practice(6)))
        assertEquals(ReminderMessage.Daily, message(practice(9), practice(8)))
        assertEquals(ReminderMessage.KeepStreak(10, 4), message(practice(9), practice(8), practice(7)))
    }

    @Test
    fun `하루에 한 번만 보낸다`() {
        assertNull(message(usage = opened(10, sent = 10)))
        assertEquals(ReminderMessage.Daily, message(usage = opened(9, sent = 9)))
    }

    @Test
    fun `7일 동안 열지 않으면 일주일에 한 번, 30일이면 멈춘다`() {
        assertEquals(ReminderMessage.Daily, message(usage = opened(4, sent = 9)))
        assertNull(message(usage = opened(3, sent = 9)))
        assertEquals(ReminderMessage.Daily, message(usage = opened(3, sent = 3)))
        assertNull(message(now = at(31, 20), usage = opened(1)))
    }

    @Test
    fun `고르지 않은 요일이거나 시각에서 많이 늦으면 보내지 않는다`() {
        assertNull(message(reminder = everyDay.copy(days = setOf(DayOfWeek.MONDAY))))
        assertEquals(ReminderMessage.Daily, message(now = at(10, 22, 59)))
        assertNull(message(now = at(10, 23)))
        // 자정을 넘겨 울렸다.
        assertNull(message(now = at(11, 0, 10), reminder = everyDay.copy(time = LocalTime.of(23, 30))))
    }

    @Test
    fun `추천 시각은 자주 시작한 시간대이고 기록이 적거나 늦은 밤이면 저녁 8시다`() {
        fun suggested(vararg hours: Int) =
            calculator(at(20, 12)).suggestedTime(hours.mapIndexed { i, hour -> practice(i + 1, hour = hour) })

        assertEquals(LocalTime.of(18, 0), suggested(18, 18, 9, 18, 9))
        // 횟수가 같으면 최근 것.
        assertEquals(LocalTime.of(9, 0), suggested(18, 18, 21, 9, 9))
        assertEquals(LocalTime.of(20, 0), suggested(18, 18, 18, 18))
        assertEquals(LocalTime.of(20, 0), suggested(1, 1, 1, 1, 1))
    }

    @Test
    fun `3일 이어서 연습했고 켜 본 적이 없을 때만 권한다`() {
        assertTrue(canOfferReminder(PracticeReminder(), streak = 3))
        assertFalse(canOfferReminder(PracticeReminder(), streak = 2))
        assertFalse(canOfferReminder(everyDay, streak = 3))
        assertFalse(canOfferReminder(everyDay.copy(isOn = false), streak = 3))
    }

    @Test
    fun `하나 남은 요일은 끄지 않는다`() {
        val monday = everyDay.copy(days = setOf(DayOfWeek.MONDAY))
        assertEquals(monday, monday.toggled(DayOfWeek.MONDAY))
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), monday.toggled(DayOfWeek.FRIDAY).days)
    }
}
