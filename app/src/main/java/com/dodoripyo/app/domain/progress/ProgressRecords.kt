package com.dodoripyo.app.domain.progress

import com.dodoripyo.app.domain.model.PracticeRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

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
