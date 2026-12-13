package com.dodoripyo.app.domain.progress

private const val ROUTINE_BONUS_XP = 10

/** 세션에서 얻은 XP의 임시 계산: 연습 분 + 루틴 완주 보너스. M5의 성장 계산으로 바꾼다. */
fun sessionXp(activeSeconds: Int, isRoutineCompleted: Boolean): Int =
    activeSeconds / 60 + if (isRoutineCompleted) ROUTINE_BONUS_XP else 0
