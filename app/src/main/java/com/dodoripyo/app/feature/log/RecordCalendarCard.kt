package com.dodoripyo.app.feature.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoChip
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.color
import com.dodoripyo.app.core.designsystem.dayText
import com.dodoripyo.app.core.designsystem.hoursText
import com.dodoripyo.app.core.designsystem.instrumentColor
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.Instrument
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val CellHeight = 58.dp
private val DayCircle = 28.dp
private val BadgeHeight = 6.dp
private const val FUTURE_ALPHA = 0.35f

/** 달을 넘기는 머리글, 날짜 칸, 이 달의 합계. 날짜 칸에는 그날 연습한 악기를 색 띠로 보여 준다. */
@Composable
internal fun RecordCalendarCard(
    month: RecordMonth,
    today: LocalDate,
    selected: LocalDate?,
    onMonth: (YearMonth) -> Unit,
    onDay: (LocalDate) -> Unit
) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            MonthHeader(month, today, onMonth)
            WeekdayRow()
            Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)) {
                month.weeks.forEach { week ->
                    Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)) {
                        week.forEach { date ->
                            val cell = Modifier.weight(1f).height(CellHeight)
                            if (date == null) {
                                Spacer(cell)
                            } else {
                                DayCell(date, month.days[date].orEmpty(), today, date == selected, cell) { onDay(date) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(month: RecordMonth, today: LocalDate, onMonth: (YearMonth) -> Unit) {
    val thisMonth = YearMonth.from(today)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onMonth(month.month.minusMonths(1)) }) {
            Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.calendar_previous))
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = numberText(monthText(month.month)),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            Caption(
                if (month.practicedDays == 0) {
                    stringResource(R.string.calendar_no_practice)
                } else {
                    stringResource(R.string.calendar_summary, month.practicedDays, hoursText(month.minutes))
                }
            )
        }
        // 아직 오지 않은 달에는 볼 기록이 없다.
        IconButton(onClick = { onMonth(month.month.plusMonths(1)) }, enabled = month.month < thisMonth) {
            Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.calendar_next))
        }
    }
}

@Composable
private fun WeekdayRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)) {
        // 일요일부터 시작한다.
        (0L until DayOfWeek.entries.size).forEach { offset ->
            Text(
                text = DayOfWeek.SUNDAY.plus(offset).getDisplayName(TextStyle.NARROW, Locale.KOREA),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).clearAndSetSemantics {}
            )
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    practiced: List<InstrumentMinutes>,
    today: LocalDate,
    isSelected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isToday = date == today
    val shape = RoundedCornerShape(DodoRadius.button)
    val minutes = practiced.sumOf { it.minutes }
    val names = practiced.map { stringResource(R.string.calendar_instrument, it.name, it.minutes) }
    val description = (
        listOf(dayText(date, today)) +
            names.ifEmpty { listOf(stringResource(R.string.calendar_no_practice)) }
        )
        .joinToString(", ")
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (isSelected) colors.primaryContainer else Color.Transparent)
            .border(1.dp, if (isSelected) colors.primary else Color.Transparent, shape)
            .selectable(selected = isSelected, enabled = date <= today, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .padding(top = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(
                DayCircle
            ).background(if (isToday) colors.primary else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = numberText(date.dayOfMonth.toString()),
                style = MaterialTheme.typography.labelLarge,
                color = when {
                    isToday -> colors.onPrimary
                    date > today -> colors.onSurfaceVariant.copy(alpha = FUTURE_ALPHA)
                    practiced.isEmpty() -> colors.onSurfaceVariant
                    else -> colors.onSurface
                }
            )
        }
        if (practiced.isNotEmpty()) {
            InstrumentBar(practiced, Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp))
            Text(
                text = numberText(shortDuration(minutes)),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                color = colors.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/** 악기 색 조각. 길이는 연습한 시간의 비율이고, 짧게 한 악기도 보이게 최소 길이를 둔다. */
@Composable
private fun InstrumentBar(practiced: List<InstrumentMinutes>, modifier: Modifier) {
    val total = practiced.sumOf { it.minutes }.coerceAtLeast(1)
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        practiced.forEach {
            Box(
                Modifier
                    .weight((it.minutes.toFloat() / total).coerceAtLeast(MIN_SHARE))
                    .height(BadgeHeight)
                    .background(instrumentColor(it.color), CircleShape)
            )
        }
    }
}

private const val MIN_SHARE = 0.2f

/** 이 달에 연습한 악기와 시간. 누르면 그 악기만 본다. */
@Composable
internal fun InstrumentTotals(month: RecordMonth, selected: Instrument?, onSelect: (String?) -> Unit) {
    // 고른 악기를 이 달에 연습하지 않았어도 거르기를 풀 수 있게 칩을 남긴다.
    val totals = if (selected == null || month.totals.any { it.instrumentId == selected.id }) {
        month.totals
    } else {
        month.totals + InstrumentMinutes(selected.id, selected.name, selected.color, 0)
    }
    if (totals.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        totals.forEach {
            val isSelected = it.instrumentId == selected?.id
            DodoChip(
                label = stringResource(R.string.calendar_total, it.name, hoursText(it.minutes)),
                isSelected = isSelected,
                onClick = { onSelect(if (isSelected) null else it.instrumentId) },
                dot = instrumentColor(it.color)
            )
        }
    }
}

@Composable
private fun monthText(month: YearMonth): String =
    DateTimeFormatter.ofPattern(stringResource(R.string.calendar_month_pattern), Locale.KOREA).format(month)

// 좁은 칸이라 한 시간이 넘으면 "1:20"으로 적는다.
@Composable
private fun shortDuration(minutes: Int): String = if (minutes < 60) {
    stringResource(R.string.duration_minutes, minutes)
} else {
    "%d:%02d".format(Locale.ROOT, minutes / 60, minutes % 60)
}
