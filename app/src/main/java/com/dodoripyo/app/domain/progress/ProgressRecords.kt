package com.dodoripyo.app.domain.progress

import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 성장 계산에 넣는 끝난(DONE) 세션 하나. 계산한 값은 저장하지 않는다. */
data class SessionRecord(
    val instrumentId: String,
    val startedAt: Long,
    val activeSeconds: Int,
    val routineCompleted: Boolean,
    val items: List<ItemRecord> = emptyList()
)

/** 세션에서 연습한 항목 하나. */
data class ItemRecord(
    val type: ItemType,
    val activeSeconds: Int,
    /** 완료한 세트의 실제 값 합. 횟수형은 회수, 시간형은 초다. */
    val completedReps: Int,
    val xpPerRep: Int
)

fun PracticeRecord.toSessionRecord() = SessionRecord(
    instrumentId = instrumentId,
    startedAt = startedAt,
    activeSeconds = activeSeconds,
    routineCompleted = routineCompleted,
    items = items.map { ItemRecord(it.type, it.activeSeconds, it.completedReps, it.xpPerRep) }
)

internal fun SessionRecord.date(zone: ZoneId): LocalDate = Instant.ofEpochMilli(startedAt).atZone(zone).toLocalDate()

/** 날짜별 연습 초. 자정을 넘긴 세션은 시작한 날에 모두 넣는다. */
internal fun secondsByDate(sessions: List<SessionRecord>, zone: ZoneId): Map<LocalDate, Int> = sessions
    .groupBy { it.date(zone) }
    .mapValues { (_, day) -> day.sumOf { it.activeSeconds } }
