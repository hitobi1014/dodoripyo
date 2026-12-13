package com.dodoripyo.app.feature.log

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 오늘, 어제, "3월 2일". 올해가 아니면 연도를 붙인다. */
@Composable
internal fun dayText(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(R.string.log_today)

    today.minusDays(1) -> stringResource(R.string.log_yesterday)

    else -> {
        val pattern = if (date.year == today.year) R.string.log_date_pattern else R.string.log_date_year_pattern
        DateTimeFormatter.ofPattern(stringResource(pattern), Locale.KOREA).format(date)
    }
}
