package com.dodoripyo.app.domain.progress

import com.dodoripyo.app.domain.model.PracticeRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** 성장 계산에 넣는 끝난(DONE) 세션 하나. 계산한 값은 저장하지 않는다. */
data class SessionRecord(
    val instrumentId: String,
    val startedAt: Long,
    val activeSeconds: Int,
    val routineCompleted: Boolean
)

fun PracticeRecord.toSessionRecord() = SessionRecord(
    instrumentId = instrumentId,
    startedAt = startedAt,
    activeSeconds = activeSeconds,
    routineCompleted = routineCompleted
)

internal fun SessionRecord.date(zone: ZoneId): LocalDate = Instant.ofEpochMilli(startedAt).atZone(zone).toLocalDate()

/** 날짜별 연습 초. 자정을 넘긴 세션은 시작한 날에 모두 넣는다. */
internal fun secondsByDate(sessions: List<SessionRecord>, zone: ZoneId): Map<LocalDate, Int> = sessions
    .groupBy { it.date(zone) }
    .mapValues { (_, day) -> day.sumOf { it.activeSeconds } }

/** 마지막으로 연습한 날과 [today] 사이에 쉰 날수. 연습한 적이 없으면 0이다. */
internal fun restDays(secondsByDate: Map<LocalDate, Int>, today: LocalDate): Long =
    secondsByDate.keys.filter { it < today }.maxOrNull()?.let { ChronoUnit.DAYS.between(it, today) - 1 } ?: 0
