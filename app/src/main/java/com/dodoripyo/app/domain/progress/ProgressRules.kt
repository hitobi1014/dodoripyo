package com.dodoripyo.app.domain.progress

/** 성장 계산의 숫자. 써 보면서 여기만 바꾼다. */
object ProgressRules {
    const val SECONDS_PER_MINUTE = 60

    /** 연습 1분이 1 XP다. */
    const val SECONDS_PER_XP = SECONDS_PER_MINUTE

    /** 루틴을 모두 끝낸 세션의 전체 XP 보너스. */
    const val ROUTINE_BONUS_XP = 10

    /** 레벨 n은 누적 XP가 [LEVEL_XP_FACTOR] × n² 이상이어야 한다. */
    const val LEVEL_XP_FACTOR = 10
    const val MIN_LEVEL = 1

    const val STUDENT_LEVEL = 5
    const val PERFORMER_LEVEL = 10
    const val SKILLED_LEVEL = 20
    const val MAESTRO_LEVEL = 30

    /** 잔디 1~4단계가 시작하는 분. 첫 값보다 적으면 0단계다. */
    val GRASS_LEVEL_MINUTES = listOf(1, 15, 30, 60)

    const val DEFAULT_STREAK_MIN_MINUTES = 10

    const val SECONDS_PER_HOUR = 3_600L

    /** 사후 입력은 하루 합계가 이 분을 넘을 수 없다. */
    const val DAILY_LIMIT_MINUTES = 600

    /** 연속 연습일 업적. */
    const val SHORT_STREAK_DAYS = 7
    const val LONG_STREAK_DAYS = 30

    /** 누적 연습 시간 업적. */
    const val SHORT_TOTAL_HOURS = 10
    const val LONG_TOTAL_HOURS = 100
}
