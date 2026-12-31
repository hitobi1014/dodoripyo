package com.dodoripyo.app.domain.progress

import com.dodoripyo.app.domain.model.PracticeReminder
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** 연습 알림이 하는 말의 종류. 문구는 보내는 쪽이 고른다. */
sealed interface ReminderMessage {
    data object Daily : ReminderMessage

    /** 오늘 [minutes]분을 채우면 연속 [day]일째다. */
    data class KeepStreak(val minutes: Int, val day: Int) : ReminderMessage

    /** 며칠 쉬었다. */
    data object Rest : ReminderMessage
}

/** 앱을 마지막으로 연 시각과 알림을 마지막으로 보낸 시각. 기기마다 다르므로 백업하지 않는다. */
data class ReminderUsage(val lastOpenedAt: Long? = null, val lastSentAt: Long? = null)

/** 연습 알림을 언제, 어떤 말로 보낼지 정한다. 시각은 [clock]의 시간대를 따른다. */
class ReminderCalculator(private val clock: Clock) {
    /** 다음 알림 시각(epoch 밀리초). 꺼져 있거나 앱을 오래 열지 않아 멈췄으면 null이다. */
    fun nextAt(reminder: PracticeReminder, usage: ReminderUsage): Long? {
        if (!reminder.isOn || daysAway(usage) >= ProgressRules.REMINDER_STOP_DAYS) return null
        val now = clock.instant()
        return generateSequence(LocalDate.now(clock)) { it.plusDays(1) }
            .take(DAYS_PER_WEEK + 1)
            .filter { it.dayOfWeek in reminder.days }
            .map { it.atTime(reminder.timeOrDefault).atZone(clock.zone).toInstant() }
            .firstOrNull { it > now }
            ?.toEpochMilli()
    }

    /** 알람이 울린 지금 보낼 말. 보내지 않을 때는 null이다. */
    fun message(
        reminder: PracticeReminder,
        usage: ReminderUsage,
        sessions: List<SessionRecord>,
        streakMinMinutes: Int
    ): ReminderMessage? {
        val today = LocalDate.now(clock)
        val seconds = secondsByDate(sessions, clock.zone).filterValues { it > 0 }
        if (!isDue(reminder) || today in seconds || !isSpaced(usage, today)) return null
        val streak = StreakCalculator(clock).streak(sessions, streakMinMinutes)
        return when {
            restDays(seconds, today) >= ProgressRules.COMEBACK_REST_DAYS -> ReminderMessage.Rest
            streak >= ProgressRules.KEEP_STREAK_DAYS -> ReminderMessage.KeepStreak(streakMinMinutes, streak + 1)
            else -> ReminderMessage.Daily
        }
    }

    /** 최근에 연습을 가장 많이 시작한 시간대. 기록이 적거나 늦은 밤이면 저녁 8시다. */
    fun suggestedTime(sessions: List<SessionRecord>): LocalTime {
        val from = LocalDate.now(clock).minusDays(ProgressRules.REMINDER_RECENT_DAYS)
        val hours = sessions.filter { it.date(clock.zone) >= from }
            .sortedByDescending { it.startedAt }
            .map { Instant.ofEpochMilli(it.startedAt).atZone(clock.zone).hour }
        if (hours.size < ProgressRules.REMINDER_MIN_SESSIONS) return PracticeReminder.DEFAULT_TIME
        // 횟수가 같으면 더 최근에 연습한 시간대가 먼저 나온다.
        val hour = hours.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
        return hour?.takeIf { it in ProgressRules.REMINDER_HOURS }?.let { LocalTime.of(it, 0) }
            ?: PracticeReminder.DEFAULT_TIME
    }

    // 폰이 절전에서 늦게 깨어나 때를 놓친 알람은 보내지 않는다.
    private fun isDue(reminder: PracticeReminder): Boolean {
        val now = LocalDateTime.now(clock)
        val due = now.toLocalDate().atTime(reminder.timeOrDefault)
        return reminder.isOn && now.dayOfWeek in reminder.days &&
            now >= due && now < due.plusHours(ProgressRules.REMINDER_LATE_HOURS)
    }

    // 하루에 한 번, 앱을 오래 열지 않으면 일주일에 한 번만 보낸다.
    private fun isSpaced(usage: ReminderUsage, today: LocalDate): Boolean {
        val away = daysAway(usage)
        if (away >= ProgressRules.REMINDER_STOP_DAYS) return false
        val sinceSent = usage.lastSentAt?.let { ChronoUnit.DAYS.between(dateOf(it), today) } ?: return true
        return sinceSent >= if (away >= ProgressRules.REMINDER_WEEKLY_DAYS) DAYS_PER_WEEK else 1
    }

    private fun daysAway(usage: ReminderUsage): Long =
        usage.lastOpenedAt?.let { ChronoUnit.DAYS.between(dateOf(it), LocalDate.now(clock)) } ?: 0

    private fun dateOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(clock.zone).toLocalDate()

    private companion object {
        const val DAYS_PER_WEEK = 7
    }
}

/** 저장 화면에서 연습 알림을 권할지. 한 번이라도 켜 봤으면 권하지 않는다. */
fun canOfferReminder(reminder: PracticeReminder, streak: Int): Boolean =
    !reminder.isOn && reminder.time == null && streak >= ProgressRules.REMINDER_OFFER_STREAK_DAYS
