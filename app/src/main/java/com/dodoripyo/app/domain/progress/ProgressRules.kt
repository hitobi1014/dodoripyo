package com.dodoripyo.app.domain.progress

/** 성장 계산의 숫자. 써 보면서 여기만 바꾼다. */
object ProgressRules {
    const val SECONDS_PER_MINUTE = 60

    /** 연습 1분이 1 XP다. */
    const val SECONDS_PER_XP = SECONDS_PER_MINUTE

    /** 루틴을 모두 끝낸 세션의 전체 XP 보너스. */
    const val ROUTINE_BONUS_XP = 10

    /**
     * k = 레벨 − 1일 때 누적 XP는 [LEVEL_XP_SQUARE] × k² + [LEVEL_XP_LINEAR] × k다.
     * 하루 45분이면 오케스트라가 완성되는 81레벨까지 2년 2개월(600시간)이 걸린다.
     */
    const val LEVEL_XP_SQUARE = 5
    const val LEVEL_XP_LINEAR = 50
    const val MIN_LEVEL = 1

    /** 레벨 아이콘 하나에 쌓이는 음표 수. */
    const val NOTES_PER_ICON = 3

    /** 캐릭터가 "오랜만"이라고 말하는, 연습을 쉰 날수. */
    const val COMEBACK_REST_DAYS = 3

    /** 다음 레벨까지 남은 XP가 이 이하이면 곧 오른다고 알려 준다. */
    const val NEAR_LEVEL_UP_XP = 15

    /** 연속 연습일이 이만큼 이어졌고 이 시각이 지났는데 아직이면 알려 준다. */
    const val KEEP_STREAK_DAYS = 3
    const val EVENING_HOUR = 18

    /** 앱을 이만큼 열지 않으면 연습 알림을 일주일에 한 번으로 줄이고, 더 지나면 멈춘다. */
    const val REMINDER_WEEKLY_DAYS = 7
    const val REMINDER_STOP_DAYS = 30

    /** 정한 시각에서 이만큼 지나면 그날 알림은 보내지 않는다. */
    const val REMINDER_LATE_HOURS = 3L

    /** 이만큼 이어서 연습한 날의 저장 화면에서 연습 알림을 권한다. */
    const val REMINDER_OFFER_STREAK_DAYS = 3

    /** 알림 시각을 추천할 때 보는 최근 날수, 필요한 연습 횟수, 추천할 수 있는 시. */
    const val REMINDER_RECENT_DAYS = 30L
    const val REMINDER_MIN_SESSIONS = 5
    val REMINDER_HOURS = 7..22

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
