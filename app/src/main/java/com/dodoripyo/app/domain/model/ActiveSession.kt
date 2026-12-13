package com.dodoripyo.app.domain.model

data class SessionSet(val id: String, val target: Int, val actual: Int, val isDone: Boolean)

/** 세션에 담긴 항목. 목표와 휴식은 시작할 때 복사한 값이다. */
data class SessionEntry(
    val id: String,
    val itemId: String,
    val name: String,
    val type: ItemType,
    val restSeconds: Int,
    /** 지나간 차례에 쌓인 시간. 지금 차례의 시간은 [SessionClock]으로 더한다. */
    val activeSeconds: Int,
    val sets: List<SessionSet>
)

data class ActiveSession(
    val id: String,
    val instrumentId: String,
    val routineId: String?,
    val clock: SessionClock,
    val entries: List<SessionEntry>
) {
    val incompleteSetCount: Int get() = entries.sumOf { entry -> entry.sets.count { !it.isDone } }
}
