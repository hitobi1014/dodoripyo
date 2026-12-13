package com.dodoripyo.app.domain.progress

import com.dodoripyo.app.domain.model.ItemType

object XpCalculator {
    /** 세션 하나의 전체 XP: 다 채운 분 + 루틴 완주 보너스. */
    fun sessionXp(activeSeconds: Int, isRoutineCompleted: Boolean): Int = activeSeconds / ProgressRules.SECONDS_PER_XP +
        if (isRoutineCompleted) ProgressRules.ROUTINE_BONUS_XP else 0

    fun totalXp(sessions: List<SessionRecord>): Int =
        sessions.sumOf { sessionXp(it.activeSeconds, it.routineCompleted) }

    /** 그 악기 세션의 항목별 분 + 횟수형 완료 회수 × 항목 무게. */
    fun instrumentXp(sessions: List<SessionRecord>, instrumentId: String): Int = sessions
        .filter { it.instrumentId == instrumentId }
        .sumOf { session -> session.items.sumOf(::itemXp) }

    private fun itemXp(item: ItemRecord): Int {
        // 시간형의 완료 값은 초라서 항목 시간에 이미 들어 있다.
        val reps = if (item.type == ItemType.REPS) item.completedReps * item.xpPerRep else 0
        return item.activeSeconds / ProgressRules.SECONDS_PER_XP + reps
    }
}
