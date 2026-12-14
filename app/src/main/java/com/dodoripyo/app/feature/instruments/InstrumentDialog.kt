package com.dodoripyo.app.feature.instruments

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.InstrumentColors
import com.dodoripyo.app.core.designsystem.instrumentColor
import com.dodoripyo.app.domain.model.Instrument

/** 악기 추가([instrument]가 null)·수정 창. */
@Composable
internal fun InstrumentDialog(
    instrument: Instrument?,
    isDefault: Boolean,
    onSave: (String, Int) -> Unit,
    onSetDefault: () -> Unit,
    onArchive: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable(instrument?.id) { mutableStateOf(instrument?.name.orEmpty()) }
    var color by rememberSaveable(instrument?.id) {
        mutableIntStateOf(instrument?.let { instrumentColor(it.color).toArgb() } ?: InstrumentColors.first().toArgb())
    }
    val title = if (instrument == null) R.string.instruments_add else R.string.instruments_edit

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
                OutlinedTextField(
                    shape = MaterialTheme.shapes.medium,
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.instruments_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ColorPicker(selected = color, onSelect = { color = it })
                if (instrument != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                        TextButton(onClick = onSetDefault, enabled = !isDefault) {
                            Text(stringResource(R.string.instruments_set_default))
                        }
                        TextButton(onClick = onArchive) { Text(stringResource(R.string.instruments_archive)) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, color) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun ColorPicker(selected: Int, onSelect: (Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        InstrumentColors.forEachIndexed { index, option ->
            val isSelected = option.toArgb() == selected
            val description = stringResource(R.string.instruments_color, index + 1)
            // 색 여섯 개가 창 너비에 들어가도록 터치 칸은 40dp로 둔다.
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(option.toArgb()) }
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center
            ) {
                val ring = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .border(2.dp, ring, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.size(24.dp).background(option, CircleShape))
                }
            }
        }
    }
}
