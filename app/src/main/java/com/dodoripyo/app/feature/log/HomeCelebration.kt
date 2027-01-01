package com.dodoripyo.app.feature.log

import java.time.LocalDate

/** 홈이 마지막으로 보여 준 오늘의 값. */
data class HomeSeen(val date: LocalDate, val todayMinutes: Int, val todayLevel: Int, val streak: Int)

/** 연습을 저장하고 처음 온 홈에서 한 번 보여 줄 움직임. */
data class HomeCelebration(
    /** 연습하기 전 오늘 잔디의 단계(0~4). */
    val grassLevelFrom: Int,
    /** 늘어나기 전의 연속 연습일. 늘지 않았으면 null. */
    val streakFrom: Int?
)

/** 앱을 새로 열어 [seen]이 없거나 오늘 연습이 늘지 않았으면 null이다. 다른 날의 기록이 바뀐 것은 세지 않는다. */
internal fun homeCelebration(seen: HomeSeen?, now: HomeSeen): HomeCelebration? {
    if (seen == null) return null
    val isSameDay = seen.date == now.date
    val minutesBefore = if (isSameDay) seen.todayMinutes else 0
    if (now.todayMinutes <= minutesBefore) return null
    return HomeCelebration(
        grassLevelFrom = if (isSameDay) seen.todayLevel else 0,
        streakFrom = seen.streak.takeIf { now.streak > it }
    )
}
