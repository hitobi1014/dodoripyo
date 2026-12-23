package com.dodoripyo.app.core.common

/** 시간 입력에서 받을 수 있는 가장 큰 분. */
const val MAX_DURATION_MINUTES = 999

private const val SECONDS_PER_MINUTE = 60
private const val SECOND_DIGITS = 2

/**
 * 시간 입력창의 한 번의 입력 결과.
 * [text]는 창에 보일 글자, [seconds]는 그 글자가 뜻하는 초, [isTooLarge]는 999분을 넘겨서 입력을 막았다는 뜻이다.
 */
data class DurationInput(val text: String, val seconds: Int, val isTooLarge: Boolean = false)

/** 90 → "1:30". */
fun Int.toDurationText(): String {
    val seconds = (this % SECONDS_PER_MINUTE).toString().padStart(2, '0')
    return "${this / SECONDS_PER_MINUTE}:$seconds"
}

/**
 * 시간 입력창의 글자를 고친다. 콜론 없이 숫자만 넣으면 끝 두 자리가 초다(1000 → 10:00).
 * 콜론을 넣으면 그대로 따르고, 3자리부터는 바로 콜론을 붙인다(500 → 5:00).
 * 초가 60 이상이면 분으로 올리고(190 → 2:30), 999분을 넘기는 입력은 [previous]로 되돌린다.
 */
fun parseDurationInput(previous: String, typed: String): DurationInput {
    val parsed = parse(typed.filter { it.isDigit() || it == ':' })
    if (parsed.minutes > MAX_DURATION_MINUTES) {
        val kept = parse(previous)
        return DurationInput(kept.text, kept.totalSeconds, isTooLarge = true)
    }
    return DurationInput(parsed.text, parsed.totalSeconds)
}

private class Parsed(val minutes: Int, val text: String, val totalSeconds: Int)

private fun parse(raw: String): Parsed {
    val colon = raw.indexOf(':')
    val tail = if (colon >= 0) raw.substring(colon + 1).filter { it.isDigit() } else ""
    // 콜론 뒤가 두 자리를 넘으면 이어서 친 숫자로 보고 콜론 없이 다시 읽는다. (5:00 뒤에 0 → 50:00)
    val keepsColon = colon >= 0 && tail.length <= SECOND_DIGITS
    return if (keepsColon) {
        val minuteDigits = raw.substring(0, colon).filter { it.isDigit() }
        build(minuteDigits, tail, hasColon = true)
    } else {
        val digits = raw.filter { it.isDigit() }.trimStart('0')
        if (digits.length <= SECOND_DIGITS) {
            build("", digits, hasColon = false)
        } else {
            build(digits.dropLast(SECOND_DIGITS), digits.takeLast(SECOND_DIGITS), hasColon = true)
        }
    }
}

private fun build(minuteDigits: String, secondDigits: String, hasColon: Boolean): Parsed {
    // 자리가 너무 길면 Int가 넘치기 전에 큰 값으로 처리한다.
    val minutes = minuteDigits.trimStart('0').let { if (it.length > 4) Int.MAX_VALUE else it.toIntOrNull() ?: 0 }
    if (minutes == Int.MAX_VALUE) return Parsed(minutes, "", 0)
    val seconds = secondDigits.toIntOrNull() ?: 0
    val total = minutes * SECONDS_PER_MINUTE + seconds
    val text = when {
        hasColon -> "${minuteDigits.trimStart('0').ifEmpty { if (minuteDigits.isEmpty()) "" else "0" }}:$secondDigits"
        else -> secondDigits
    }
    // 분이 올림으로 999를 넘는 경우(999:99)도 막는다.
    val carriedMinutes = total / SECONDS_PER_MINUTE
    return Parsed(carriedMinutes, text, total)
}
