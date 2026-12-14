package com.dodoripyo.app.domain.progress

import com.dodoripyo.app.domain.model.ManualEntry

enum class ManualEntryError {
    FUTURE,
    NO_DURATION,

    /** 시간형 세트의 합이 총 시간보다 길다. 악기 XP가 상한을 넘어 부푼다. */
    SETS_LONGER_THAN_TOTAL,
    DAILY_LIMIT
}

/** [secondsThatDay]는 그날 이미 저장한 연습 시간이다. 문제가 없으면 null. */
fun checkManualEntry(entry: ManualEntry, secondsThatDay: Int, now: Long): ManualEntryError? {
    val seconds = entry.minutes * ProgressRules.SECONDS_PER_MINUTE
    return when {
        entry.startedAt > now -> ManualEntryError.FUTURE

        entry.minutes < 1 -> ManualEntryError.NO_DURATION

        entry.items.sumOf { it.activeSeconds } > seconds -> ManualEntryError.SETS_LONGER_THAN_TOTAL

        secondsThatDay + seconds > ProgressRules.DAILY_LIMIT_MINUTES * ProgressRules.SECONDS_PER_MINUTE ->
            ManualEntryError.DAILY_LIMIT

        else -> null
    }
}
