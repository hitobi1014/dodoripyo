package com.dodoripyo.app.domain.progress

import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** 날짜와 "오늘"은 [clock]의 시간대를 따른다. */
class StreakCalculator @Inject constructor(private val clock: Clock) {
    /** 하루 합계가 [minMinutes] 이상인 날이 오늘부터, 오늘이 아직이면 어제부터 이어진 수(Q14). */
    fun streak(sessions: List<SessionRecord>, minMinutes: Int = ProgressRules.DEFAULT_STREAK_MIN_MINUTES): Int {
        val practiced = secondsByDate(sessions, clock.zone).filterValues {
            it >=
                minMinutes * ProgressRules.SECONDS_PER_MINUTE
        }.keys
        val today = LocalDate.now(clock)
        val start = if (today in practiced) today else today.minusDays(1)
        return generateSequence(start) { it.minusDays(1) }.takeWhile { it in practiced }.count()
    }
}
