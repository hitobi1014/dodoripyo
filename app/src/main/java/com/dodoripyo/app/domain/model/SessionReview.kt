package com.dodoripyo.app.domain.model

import androidx.compose.foundation.layout.size

/** 루틴으로 시작한 세션을 끝낼 때 보는 것. */
data class RoutineReview(
    val isCompleted: Boolean,
    /** 루틴에 반영할 새 항목 목록. 바꾼 것이 없으면 null. */
    val updatedEntries: List<RoutineEntry>?
)

/** 루틴의 모든 항목이 목표 세트 수만큼 끝났는지. 보관한 항목은 세션에 없으므로 뺀다. */
fun isRoutineCompleted(routine: List<RoutineEntry>, session: List<SessionEntry>): Boolean {
    val required = routine.filterNot { it.isArchivedItem }
        .groupBy { it.itemId }
        .mapValues { (_, entries) -> entries.sumOf { it.targets.size } }
    val done = session.groupBy { it.itemId }
        .mapValues { (_, entries) -> entries.sumOf { entry -> entry.sets.count { it.isDone } } }
    return required.isNotEmpty() && required.all { (itemId, count) -> (done[itemId] ?: 0) >= count }
}

/**
 * 세션의 항목 순서와 세트 목표를 반영한 루틴 칸. 루틴과 같으면 null이다.
 * 세트가 없는 항목은 뺀 것으로 보고, 보관한 항목의 칸은 제자리에 남긴다.
 */
fun updatedRoutineEntries(
    routine: List<RoutineEntry>,
    session: List<SessionEntry>,
    newId: () -> String
): List<RoutineEntry>? {
    val (archived, active) = routine.partition { it.isArchivedItem }
    val archivedItems = archived.map { it.itemId }.toSet()
    val unused = active.toMutableList()
    val updated = session.filter { it.sets.isNotEmpty() && it.itemId !in archivedItems }.map { entry ->
        val old = unused.firstOrNull { it.itemId == entry.itemId }?.also { unused.remove(it) }
        RoutineEntry(
            id = old?.id ?: newId(),
            itemId = entry.itemId,
            name = entry.name,
            type = entry.type,
            targets = entry.routineTargets,
            restSeconds = old?.restSeconds ?: entry.restSeconds
        )
    }
    if (updated.isEmpty()) return null
    if (updated.map { it.itemId to it.targets } == active.map { it.itemId to it.targets }) return null
    val result = updated.toMutableList()
    archived.forEach { result.add(routine.indexOf(it).coerceAtMost(result.size), it) }
    return result
}
