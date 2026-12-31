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

data class HomeCharacter(
    val progress: LevelProgress,
    /** 홈에 서 있는 악기. 골라 둔 악기가 있으면 지금 레벨의 악기와 다를 수 있다. */
    val icon: LevelIcon,
    val hasPracticedToday: Boolean,
    val comment: CharacterComment
)

/** 홈에 설 악기. 고르지 않았거나, 기록을 지워 [chosen]을 아직 만나지 못한 레벨이 되면 지금 레벨의 악기다. */
fun homeIcon(chosen: LevelIcon?, level: Int): LevelIcon =
    chosen?.takeIf { LevelCalculator.firstLevel(it) <= level } ?: LevelCalculator.icon(level)

/** 새 악기를 만났는데 홈에는 골라 둔 다른 악기가 서 있어, 바꿔 세울지 권할 때 true다. */
fun canOfferHome(chosen: LevelIcon?, fromLevel: Int, level: Int): Boolean {
    val new = LevelCalculator.icon(level)
    return LevelCalculator.icon(fromLevel) != new && homeIcon(chosen, level) != new
}

/** 연습 기록에서 홈 캐릭터의 레벨, 기분, 할 말을 정한다. 저장하는 값은 없다. */
class CharacterCalculator(private val clock: Clock) {
    fun character(sessions: List<SessionRecord>, streakMinMinutes: Int, chosenIcon: LevelIcon? = null): HomeCharacter {
        val today = LocalDate.now(clock)
        val progress = LevelCalculator.progress(XpCalculator.totalXp(sessions))
        val icon = homeIcon(chosenIcon, progress.level)
        val seconds = secondsByDate(sessions, clock.zone).filterValues { it > 0 }
        val todaySeconds = seconds[today] ?: 0
        val comment = if (todaySeconds > 0) {
            practicedComment(sessions, today, progress, icon, todaySeconds)
        } else {
            val lastDay = seconds.keys.filter { it < today }.maxOrNull()
            val restDays = lastDay?.let { ChronoUnit.DAYS.between(it, today) - 1 }
            val streak = StreakCalculator(clock).streak(sessions, streakMinMinutes)
            waitingComment(progress, restDays ?: 0, streak, streakMinMinutes)
        }
        return HomeCharacter(progress, icon, todaySeconds > 0, comment)
    }

    private fun practicedComment(
        sessions: List<SessionRecord>,
        today: LocalDate,
        progress: LevelProgress,
        icon: LevelIcon,
        todaySeconds: Int
    ): CharacterComment {
        val before = sessions.filter { it.date(clock.zone) != today }
        val beforeLevel = LevelCalculator.progress(XpCalculator.totalXp(before)).level
        val current = LevelCalculator.icon(progress.level)
        // 새 악기의 인사라서, 골라 둔 다른 악기가 서 있으면 하지 않는다.
        return if (icon == current && LevelCalculator.icon(beforeLevel) != current) {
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
