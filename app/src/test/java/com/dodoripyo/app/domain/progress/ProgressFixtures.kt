package com.dodoripyo.app.domain.progress

import com.dodoripyo.app.domain.model.ItemType
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId

val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")

/** 2026-03-10 09:00(서울)에 멈춘 시계. */
val clock: Clock = Clock.fixed(at("2026-03-10T09:00"), SEOUL)

fun at(local: String) = LocalDateTime.parse(local).atZone(SEOUL).toInstant()

fun session(
    start: String = "2026-03-10T08:00",
    minutes: Int = 0,
    seconds: Int = minutes * 60,
    instrumentId: String = "flute",
    routineCompleted: Boolean = false,
    items: List<ItemRecord> = emptyList()
) = SessionRecord(instrumentId, at(start).toEpochMilli(), seconds, routineCompleted, items)

fun item(type: ItemType = ItemType.REPS, seconds: Int = 0, completed: Int = 0, xpPerRep: Int = 1) =
    ItemRecord(type, seconds, completed, xpPerRep)
