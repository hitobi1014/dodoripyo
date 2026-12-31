package com.dodoripyo.app.core.common

import java.time.LocalTime

private const val MAX_DIGITS = 4
private const val MINUTE_DIGITS = 2
private const val NOON = 12

/** 시각 입력창에 보일 글자. 숫자만 남기고 세 자리부터 콜론을 붙인다(730 → 7:30). 네 자리까지만 받는다. */
fun formatClockInput(typed: String): String {
    val digits = typed.filter { it in '0'..'9' }.take(MAX_DIGITS)
    if (digits.length <= MINUTE_DIGITS) return digits
    return "${digits.dropLast(MINUTE_DIGITS)}:${digits.takeLast(MINUTE_DIGITS)}"
}

/**
 * 입력한 글자가 뜻하는 시각. 콜론이 없으면 정각이다(7 → 7:00). 없는 시각이면 null.
 * 1~12시는 [isPm]을 따르고, 0시와 13~23시는 24시간제로 적은 것이라 [isPm]과 상관없다.
 */
fun parseClockInput(text: String, isPm: Boolean): LocalTime? {
    val hour = text.substringBefore(':').toIntOrNull() ?: return null
    val minute = text.substringAfter(':', "0").toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return LocalTime.of(if (hour in 1..NOON) hour % NOON + if (isPm) NOON else 0 else hour, minute)
}

/** 입력창에 처음 넣는 글자. 오전·오후는 따로 고르므로 12시간제로 적는다. */
fun LocalTime.toClockInput(): String {
    val shown = if (hour % NOON == 0) NOON else hour % NOON
    return "$shown:${minute.toString().padStart(2, '0')}"
}
