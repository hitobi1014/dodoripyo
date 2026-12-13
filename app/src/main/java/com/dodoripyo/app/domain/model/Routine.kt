package com.dodoripyo.app.domain.model

/** 루틴 안의 항목 한 칸. 목표와 휴식은 이 루틴만의 값이다. */
data class RoutineEntry(
    val id: String,
    val itemId: String,
    val name: String,
    val type: ItemType,
    val targets: List<Int>,
    val restSeconds: Int,
    val isArchivedItem: Boolean = false,
    /** 최근 기록에서 이 항목에 쓴 평균 시간. 기록이 없으면 null. */
    val averageSeconds: Int? = null
)

data class Routine(
    val id: String,
    val name: String,
    val folder: String? = null,
    val favorite: Boolean = false,
    val instrumentId: String? = null,
    val entries: List<RoutineEntry> = emptyList()
)

/**
 * 루틴을 마치는 데 걸리는 예상 시간(초). 시간형은 세트 시간의 합, 횟수형은 최근 평균에 세트 사이 휴식을 더한다.
 * 기록이 없는 횟수형과 보관한 항목은 빼며, 계산할 항목이 하나도 없으면 null.
 */
fun estimatedSeconds(entries: List<RoutineEntry>): Int? = entries.filterNot { it.isArchivedItem }
    .mapNotNull { entry ->
        val practice = when (entry.type) {
            ItemType.TIME -> entry.targets.sum()
            ItemType.REPS -> entry.averageSeconds
        }
        practice?.plus(entry.restSeconds * (entry.targets.size - 1).coerceAtLeast(0))
    }
    .takeIf { it.isNotEmpty() }
    ?.sum()
