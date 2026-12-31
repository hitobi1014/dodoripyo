package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.dodoripyo.app.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private const val WEEK = 7
private const val FUTURE_ALPHA = 0.35f
private val DayHeight = 44.dp

/** 날짜 하나를 고르는 달력 창. [today]까지만 고를 수 있다. */
@Composable
fun DodoDateDialog(date: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    var picked by rememberSaveable { mutableStateOf(date) }
    var month by rememberSaveable { mutableStateOf(YearMonth.from(date)) }
    DodoDialog(
        onDismiss = onDismiss,
        title = null,
        confirm = DodoDialogAction(
            text = stringResource(R.string.saved_done),
            onClick = {
                onPick(picked)
                onDismiss()
            }
        ),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)) {
            MonthRow(month, isLast = month >= YearMonth.from(today)) { month = it }
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(WEEK) { offset ->
                    Text(
                        // 기록 달력처럼 일요일부터 시작한다.
                        text = DayOfWeek.SUNDAY.plus(offset.toLong()).getDisplayName(TextStyle.NARROW, Locale.KOREA),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clearAndSetSemantics {}
                    )
                }
            }
            monthCells(month).chunked(WEEK).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        val cell = Modifier.weight(1f).height(DayHeight)
                        if (day == null) {
                            Spacer(cell)
                        } else {
                            Day(day, today, isSelected = day == picked, cell) { picked = day }
                        }
                    }
                }
            }
        }
    }
}

/** 일요일부터 시작하는 여섯 주. 달을 넘겨도 창 높이가 바뀌지 않게 빈칸으로 채운다. */
internal fun monthCells(month: YearMonth): List<LocalDate?> {
    val blanks = month.atDay(1).dayOfWeek.value % WEEK
    return List(WEEK * 6) { index -> (index - blanks + 1).takeIf { it in 1..month.lengthOfMonth() }?.let(month::atDay) }
}

@Composable
private fun MonthRow(month: YearMonth, isLast: Boolean, onMonth: (YearMonth) -> Unit) {
    val text = DateTimeFormatter.ofPattern(stringResource(R.string.calendar_month_pattern), Locale.KOREA).format(month)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onMonth(month.minusMonths(1)) }) {
            Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.calendar_previous))
        }
        Text(
            text = numberText(text),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        IconButton(onClick = { onMonth(month.plusMonths(1)) }, enabled = !isLast) {
            Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.calendar_next))
        }
    }
}

@Composable
private fun Day(day: LocalDate, today: LocalDate, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(DodoRadius.button)
    val description = dayText(day, today)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isSelected) colors.primary else Color.Transparent)
            .border(1.dp, if (day == today) colors.primary else Color.Transparent, shape)
            .selectable(selected = isSelected, enabled = day <= today, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = numberText(day.dayOfMonth.toString()),
            style = MaterialTheme.typography.labelLarge,
            color = when {
                isSelected -> colors.onPrimary
                day > today -> colors.onSurfaceVariant.copy(alpha = FUTURE_ALPHA)
                day == today -> colors.primary
                else -> colors.onSurface
            },
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}
