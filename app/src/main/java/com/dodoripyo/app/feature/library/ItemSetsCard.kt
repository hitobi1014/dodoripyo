package com.dodoripyo.app.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.domain.model.ItemType

/** 타입, 세트 수, 세트별 목표. */
@Composable
internal fun ItemSetsCard(
    form: ItemForm,
    showErrors: Boolean,
    onChange: (ItemForm) -> Unit,
    showType: Boolean = true,
    isTypeLocked: Boolean = false
) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            if (showType) {
                Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                    ItemType.entries.forEach { type ->
                        val label = if (type == ItemType.REPS) R.string.item_type_reps else R.string.item_type_time
                        FilterChip(
                            selected = form.type == type,
                            enabled = !isTypeLocked || form.type == type,
                            onClick = { onChange(form.copy(type = type)) },
                            label = { Text(stringResource(label)) }
                        )
                    }
                }
                if (isTypeLocked) {
                    Text(
                        text = stringResource(R.string.item_type_locked),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            SetCountRow(form, onChange)
            form.sets.forEachIndexed { index, set ->
                SetRow(
                    number = index + 1,
                    type = form.type,
                    set = set,
                    isError = showErrors && !form.isSetValid(set),
                    onChange = { changed ->
                        onChange(form.copy(sets = form.sets.toMutableList().also { it[index] = changed }))
                    }
                )
            }
            if (form.sets.size > 1) {
                TextButton(onClick = { onChange(form.withSameSets()) }) {
                    Text(stringResource(R.string.item_same_sets))
                }
            }
        }
    }
}

@Composable
private fun SetCountRow(form: ItemForm, onChange: (ItemForm) -> Unit) {
    val count = form.sets.size
    val fewer = stringResource(R.string.item_fewer_sets)
    val more = stringResource(R.string.item_more_sets)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.item_field_set_count),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        DodoOutlinedButton(
            onClick = { onChange(form.withSetCount(count - 1)) },
            enabled = count > 1,
            modifier = Modifier.semantics { contentDescription = fewer }
        ) { Text(stringResource(R.string.metronome_minus_1)) }
        Text(text = count.toString(), style = MaterialTheme.typography.titleSmall)
        DodoOutlinedButton(
            onClick = { onChange(form.withSetCount(count + 1)) },
            enabled = count < MAX_SETS,
            modifier = Modifier.semantics { contentDescription = more }
        ) { Text(stringResource(R.string.metronome_plus_1)) }
    }
}

@Composable
private fun SetRow(number: Int, type: ItemType, set: SetInput, isError: Boolean, onChange: (SetInput) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = stringResource(R.string.item_set_number, number), style = MaterialTheme.typography.bodyMedium)
        if (type == ItemType.REPS) {
            DodoTextField(
                value = set.reps,
                onValueChange = { onChange(set.copy(reps = it)) },
                label = stringResource(R.string.item_field_reps),
                modifier = Modifier.weight(1f),
                error = stringResource(R.string.item_error_range, 1, MAX_REPS).takeIf { isError },
                keyboardType = KeyboardType.Number
            )
        } else {
            DodoTextField(
                value = set.minutes,
                onValueChange = { onChange(set.copy(minutes = it)) },
                label = stringResource(R.string.item_field_minutes),
                modifier = Modifier.weight(1f),
                error = stringResource(R.string.item_error_time).takeIf { isError },
                keyboardType = KeyboardType.Number
            )
            DodoTextField(
                value = set.seconds,
                onValueChange = { onChange(set.copy(seconds = it)) },
                label = stringResource(R.string.item_field_seconds),
                modifier = Modifier.weight(1f),
                error = "".takeIf { isError },
                keyboardType = KeyboardType.Number
            )
        }
    }
}
