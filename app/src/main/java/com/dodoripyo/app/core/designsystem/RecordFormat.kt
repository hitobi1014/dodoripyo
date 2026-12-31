package com.dodoripyo.app.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.DoneSet
import com.dodoripyo.app.domain.model.ItemType
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 오늘, 어제, "3월 2일". 올해가 아니면 연도를 붙인다. */
@Composable
fun dayText(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(R.string.log_today)

    today.minusDays(1) -> stringResource(R.string.log_yesterday)

    else -> {
        val pattern = if (date.year == today.year) R.string.log_date_pattern else R.string.log_date_year_pattern
        DateTimeFormatter.ofPattern(stringResource(pattern), Locale.KOREA).format(date)
    }
}

/** "1시간 20분", "2시간", "45분". */
@Composable
fun hoursText(minutes: Int): String = when {
    minutes < 60 -> stringResource(R.string.duration_minutes, minutes)
    minutes % 60 == 0 -> stringResource(R.string.duration_hours, minutes / 60)
    else -> stringResource(R.string.profile_hours_minutes, minutes / 60, minutes % 60)
}

/** 횟수형은 "5회", 시간형은 "1:30". */
@Composable
fun amountText(type: ItemType, amount: Int): String = if (type == ItemType.REPS) {
    stringResource(R.string.record_reps, amount)
} else {
    stringResource(R.string.record_time, amount / 60, amount % 60)
}

/** "5회 · 84 BPM". 메트로놈을 안 쓴 세트는 BPM이 없다. */
@Composable
fun setText(type: ItemType, set: DoneSet): String {
    val amount = amountText(type, set.actual)
    return if (set.bpm == null) amount else stringResource(R.string.record_set_bpm, amount, set.bpm)
}

/** 오후 7:30처럼 쓴 시각. */
@Composable
fun timeText(time: LocalTime): String =
    DateTimeFormatter.ofPattern(stringResource(R.string.detail_time_pattern), Locale.KOREA).format(time)
