package com.dodoripyo.app.domain.progress

object XpCalculator {
    /** 세션 하나의 전체 XP: 다 채운 분 + 루틴 완주 보너스. */
    fun sessionXp(activeSeconds: Int, isRoutineCompleted: Boolean): Int = activeSeconds / ProgressRules.SECONDS_PER_XP +
        if (isRoutineCompleted) ProgressRules.ROUTINE_BONUS_XP else 0

    fun totalXp(sessions: List<SessionRecord>): Int =
        sessions.sumOf { sessionXp(it.activeSeconds, it.routineCompleted) }
}
