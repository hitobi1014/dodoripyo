package com.dodoripyo.app.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.sp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoDatePickerDialog
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.domain.model.ItemType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** 항목 하나와 세트 입력칸. */
@Composable
internal fun ManualItemCard(item: ManualItemInput, showErrors: Boolean, viewModel: ManualEntryViewModel) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = item.name, style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = { viewModel.onRemoveItem(item.key) }) {
                    Text(stringResource(R.string.manual_remove_item))
                }
            }
            item.sets.forEachIndexed { index, set ->
                Text(
                    text = stringResource(R.string.session_set_number, index + 1),
                    style = MaterialTheme.typography.bodySmall
                )
                SetFields(item.type, set, showErrors) { viewModel.onSet(item.key, index, it) }
            }
            Row {
                TextButton(onClick = { viewModel.onAddSet(item.key) }) {
                    Text(stringResource(R.string.manual_add_set))
                }
                TextButton(onClick = { viewModel.onRemoveSet(item.key) }, enabled = item.sets.size > 1) {
                    Text(stringResource(R.string.manual_remove_set))
                }
            }
        }
    }
}

@Composable
private fun SetFields(type: ItemType, set: ManualSetInput, showErrors: Boolean, onChange: (ManualSetInput) -> Unit) {
    val invalid = stringResource(R.string.manual_error_value).takeIf { showErrors && set.amount(type) == null }
    Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        val field = Modifier.weight(1f)
        if (type == ItemType.REPS) {
            DodoTextField(
                value = set.reps,
                onValueChange = { onChange(set.copy(reps = it)) },
                label = stringResource(R.string.manual_reps),
                modifier = field,
                error = invalid,
                keyboardType = KeyboardType.Number
            )
        } else {
            DodoTextField(
                value = set.minutes,
                onValueChange = { onChange(set.copy(minutes = it)) },
                label = stringResource(R.string.manual_set_minutes),
                modifier = field,
                error = invalid,
                keyboardType = KeyboardType.Number
            )
            DodoTextField(
                value = set.seconds,
                onValueChange = { onChange(set.copy(seconds = it)) },
                label = stringResource(R.string.manual_set_seconds),
                modifier = field,
                keyboardType = KeyboardType.Number
            )
        }
        DodoTextField(
            value = set.bpm,
            onValueChange = { onChange(set.copy(bpm = it)) },
            label = stringResource(R.string.manual_bpm),
            modifier = field,
            error = stringResource(R.string.manual_error_value).takeIf { showErrors && !set.isBpmValid },
            keyboardType = KeyboardType.Number
        )
    }
}

/** 오늘까지만 고를 수 있는 달력. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PastDateDialog(date: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    // 달력은 UTC 자정의 밀리초로 날짜를 다룬다.
    fun millis(day: LocalDate) = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = millis(date),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= millis(today)

            override fun isSelectableYear(year: Int) = year <= today.year
        }
    )
    DodoDatePickerDialog(
        onDismiss = onDismiss,
        confirm = DodoDialogAction(
            text = stringResource(R.string.saved_done),
            onClick = {
                state.selectedDateMillis?.let {
                    onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                }
                onDismiss()
            }
        ),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss)
    ) { DatePicker(state = state) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StartTimeDialog(time: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute)
    DodoDialog(
        onDismiss = onDismiss,
        title = null,
        confirm = DodoDialogAction(
            text = stringResource(R.string.saved_done),
            onClick = {
                onPick(LocalTime.of(state.hour, state.minute))
                onDismiss()
            }
        ),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss)
    ) {
        // 시계의 큰 숫자는 displayLarge를 쓴다. 메트로놈용 96sp면 잘려서 여기서만 줄인다.
        val typography = MaterialTheme.typography
        val digits = typography.displayLarge.copy(fontSize = 56.sp, lineHeight = 64.sp)
        MaterialTheme(typography = typography.copy(displayLarge = digits)) {
            TimePicker(
                state = state,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                // 기본색은 모달 바탕과 같아 시계판이 보이지 않는다.
                colors = TimePickerDefaults.colors(
                    clockDialColor = MaterialTheme.colorScheme.surface,
                    timeSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    }
}
