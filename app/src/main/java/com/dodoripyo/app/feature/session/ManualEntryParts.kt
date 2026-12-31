package com.dodoripyo.app.feature.session

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoNumberField
import com.dodoripyo.app.core.designsystem.DodoSegments
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.NumberInputStyle
import com.dodoripyo.app.core.designsystem.timeText
import com.dodoripyo.app.domain.model.ItemType
import java.time.LocalTime

private val QuickMinutes = listOf(15, 30, 45, 60, 90)
private const val VALUE_DIGITS = 3
private val SetLabelWidth = 48.dp
private val DurationHeight = 80.dp

private fun digits(typed: String) = typed.filter { it in '0'..'9' }.take(VALUE_DIGITS)

/** 얼마나 연습했는지. 숫자를 바로 치거나 자주 쓰는 길이를 고르고, 언제부터 언제까지인지 아래에 보인다. */
@Composable
internal fun ManualDuration(minutes: String, time: LocalTime, isError: Boolean, onMinutes: (String) -> Unit) {
    val value = minutes.toIntOrNull()
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = stringResource(R.string.manual_minutes), style = MaterialTheme.typography.titleSmall)
                if (value != null && value > 0) {
                    val end = time.plusMinutes(value.toLong())
                    Caption(stringResource(R.string.manual_range, timeText(time), timeText(end)))
                }
            }
            DodoNumberField(
                value = minutes,
                onValueChange = { onMinutes(digits(it)) },
                label = stringResource(R.string.manual_minutes),
                unit = stringResource(R.string.manual_set_minutes),
                style = NumberInputStyle,
                minHeight = DurationHeight,
                isError = isError,
                modifier = Modifier.fillMaxWidth()
            )
            DodoSegments(
                options = QuickMinutes.map { it to stringResource(R.string.manual_quick_minutes, it) },
                selected = value,
                onSelect = { onMinutes(it.toString()) }
            )
        }
    }
}

/** 항목 하나. 세트마다 한 줄에 값과 BPM을 적고, 아래에서 세트 수를 늘리고 줄인다. */
@Composable
internal fun ManualItemCard(item: ManualItemInput, showErrors: Boolean, viewModel: ManualEntryViewModel) {
    val colors = MaterialTheme.colorScheme
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = DodoSpacing.card, end = DodoSpacing.tiny, top = DodoSpacing.tiny),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { viewModel.onRemoveItem(item.key) }) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    stringResource(R.string.manual_remove_item, item.name),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            item.sets.forEachIndexed { index, set ->
                SetFields(index + 1, item.type, set, showErrors) { viewModel.onSet(item.key, index, it) }
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = DodoSpacing.tiny, vertical = DodoSpacing.tiny),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.onRemoveSet(item.key) }, enabled = item.sets.size > 1) {
                Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.session_set_remove_last_cd))
            }
            Text(
                text = stringResource(R.string.session_set_count, item.sets.size),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { viewModel.onAddSet(item.key) }) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.session_set_add_cd))
            }
        }
    }
}

@Composable
private fun SetFields(
    number: Int,
    type: ItemType,
    set: ManualSetInput,
    showErrors: Boolean,
    onChange: (ManualSetInput) -> Unit
) {
    val name = stringResource(R.string.session_set_number, number)
    val isInvalid = showErrors && set.amount(type) == null
    Row(
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.width(SetLabelWidth)
        )
        val field = Modifier.weight(1f)
        if (type == ItemType.REPS) {
            ValueField(set.reps, name, R.string.manual_reps, isInvalid, field) { onChange(set.copy(reps = it)) }
        } else {
            ValueField(set.minutes, name, R.string.manual_set_minutes, isInvalid, field) {
                onChange(set.copy(minutes = it))
            }
            ValueField(set.seconds, name, R.string.manual_set_seconds, isInvalid, field) {
                onChange(set.copy(seconds = it))
            }
        }
        ValueField(set.bpm, name, R.string.manual_bpm, showErrors && !set.isBpmValid, Modifier.weight(1.2f)) {
            onChange(set.copy(bpm = it))
        }
    }
}

@Composable
private fun ValueField(
    value: String,
    setName: String,
    @StringRes unit: Int,
    isError: Boolean,
    modifier: Modifier,
    onChange: (String) -> Unit
) {
    val unitText = stringResource(unit)
    DodoNumberField(
        value = value,
        onValueChange = { onChange(digits(it)) },
        label = "$setName $unitText",
        unit = unitText,
        isError = isError,
        modifier = modifier
    )
}
