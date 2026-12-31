package com.dodoripyo.app.domain.model

import java.time.DayOfWeek
import java.time.LocalTime

/** 연습 알림 설정. [time]이 null이면 아직 한 번도 켜지 않은 것이다. */
data class PracticeReminder(
    val isOn: Boolean = false,
    val time: LocalTime? = null,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet()
) {
    val timeOrDefault: LocalTime get() = time ?: DEFAULT_TIME

    /** 요일을 켜고 끈다. 하나 남은 요일은 끄지 않는다. */
    fun toggled(day: DayOfWeek): PracticeReminder {
        val changed = if (day in days) days - day else days + day
        return if (changed.isEmpty()) this else copy(days = changed)
    }

    companion object {
        val DEFAULT_TIME: LocalTime = LocalTime.of(20, 0)
    }
}

private const val MINUTES_PER_DAY = 24 * 60

/** 저장한 자정부터의 분을 읽는다. 범위를 벗어난 값은 없는 것으로 본다. */
fun reminderTime(minuteOfDay: Int?): LocalTime? =
    minuteOfDay?.takeIf { it in 0 until MINUTES_PER_DAY }?.let { LocalTime.of(it / 60, it % 60) }

/** 저장한 요일 번호(월요일 1 ~ 일요일 7)를 읽는다. 맞는 값이 없으면 매일이다. */
fun reminderDays(numbers: List<Int>): Set<DayOfWeek> =
    DayOfWeek.entries.filter { it.value in numbers }.toSet().ifEmpty { DayOfWeek.entries.toSet() }
