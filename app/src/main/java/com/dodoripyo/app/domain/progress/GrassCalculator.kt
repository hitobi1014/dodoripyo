package com.dodoripyo.app.domain.progress

import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** 잔디 한 칸. [level]은 0~4다. */
data class GrassDay(val date: LocalDate, val minutes: Int, val level: Int)

/** 날짜와 "오늘"은 [clock]의 시간대를 따른다. */
class GrassCalculator @Inject constructor(private val clock: Clock) {
    /** 오늘까지 [dayCount]일을 오래된 날부터. [instrumentId]가 있으면 그 악기만 센다. */
    fun days(sessions: List<SessionRecord>, dayCount: Int, instrumentId: String? = null): List<GrassDay> {
        val filtered = sessions.filter { instrumentId == null || it.instrumentId == instrumentId }
        val seconds = secondsByDate(filtered, clock.zone)
        val today = LocalDate.now(clock)
        return (dayCount - 1 downTo 0).map { ago ->
            val date = today.minusDays(ago.toLong())
            val minutes = (seconds[date] ?: 0) / ProgressRules.SECONDS_PER_MINUTE
            GrassDay(date, minutes, level(minutes))
        }
    }

    fun level(minutes: Int): Int = ProgressRules.GRASS_LEVEL_MINUTES.count { minutes >= it }
}
