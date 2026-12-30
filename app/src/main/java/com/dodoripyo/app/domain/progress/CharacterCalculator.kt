package com.dodoripyo.app.domain.progress

import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** 홈의 캐릭터가 하는 말의 종류. 문구는 화면이 고른다. */
sealed interface CharacterComment {
    /** 오늘 연습으로 새 악기를 만났다. */
    data object NewIcon : CharacterComment

    data object Comeback : CharacterComment

    data class DoneToday(val minutes: Int) : CharacterComment

    data class NearLevelUp(val minutes: Int) : CharacterComment

    /** 오늘 [minutes]분을 채우면 연속 [day]일째다. */
    data class KeepStreak(val minutes: Int, val day: Int) : CharacterComment

    data object Daily : CharacterComment
}

data class HomeCharacter(val progress: LevelProgress, val hasPracticedToday: Boolean, val comment: CharacterComment)

/** 연습 기록에서 홈 캐릭터의 레벨, 기분, 할 말을 정한다. 저장하는 값은 없다. */
class CharacterCalculator(private val clock: Clock) {
    fun character(sessions: List<SessionRecord>, streakMinMinutes: Int): HomeCharacter {
        val today = LocalDate.now(clock)
        val progress = LevelCalculator.progress(XpCalculator.totalXp(sessions))
        val seconds = secondsByDate(sessions, clock.zone).filterValues { it > 0 }
        val todaySeconds = seconds[today] ?: 0
        val comment = if (todaySeconds > 0) {
            practicedComment(sessions, today, progress, todaySeconds)
        } else {
            val lastDay = seconds.keys.filter { it < today }.maxOrNull()
            val restDays = lastDay?.let { ChronoUnit.DAYS.between(it, today) - 1 }
            val streak = StreakCalculator(clock).streak(sessions, streakMinMinutes)
            waitingComment(progress, restDays ?: 0, streak, streakMinMinutes)
        }
        return HomeCharacter(progress, todaySeconds > 0, comment)
    }

    private fun practicedComment(
        sessions: List<SessionRecord>,
        today: LocalDate,
        progress: LevelProgress,
        todaySeconds: Int
    ): CharacterComment {
        val before = sessions.filter { it.date(clock.zone) != today }
        val beforeLevel = LevelCalculator.progress(XpCalculator.totalXp(before)).level
        return if (LevelCalculator.icon(beforeLevel) != LevelCalculator.icon(progress.level)) {
            CharacterComment.NewIcon
        } else {
            CharacterComment.DoneToday((todaySeconds / ProgressRules.SECONDS_PER_MINUTE).coerceAtLeast(1))
        }
    }

    private fun waitingComment(
        progress: LevelProgress,
        restDays: Long,
        streak: Int,
        streakMinMinutes: Int
    ): CharacterComment = when {
        restDays >= ProgressRules.COMEBACK_REST_DAYS -> CharacterComment.Comeback

        progress.remainingXp <= ProgressRules.NEAR_LEVEL_UP_XP -> CharacterComment.NearLevelUp(progress.remainingXp)

        streak >= ProgressRules.KEEP_STREAK_DAYS && LocalDateTime.now(clock).hour >= ProgressRules.EVENING_HOUR ->
            CharacterComment.KeepStreak(streakMinMinutes, streak + 1)

        else -> CharacterComment.Daily
    }
}

/** 날마다 다른 말로 시작하게 [day]만큼 돌린다. */
fun <T> rotatedByDay(lines: List<T>, day: Long): List<T> {
    if (lines.isEmpty()) return lines
    val start = Math.floorMod(day, lines.size)
    return lines.drop(start) + lines.take(start)
}
