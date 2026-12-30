package com.dodoripyo.app.feature.instruments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.ColorSwatches
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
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

    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(title),
        confirm = DodoDialogAction(
            text = stringResource(R.string.save),
            onClick = { onSave(name, color) },
            enabled = name.isNotBlank()
        ),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss)
    ) {
        DodoTextField(
            value = name,
            onValueChange = { name = it },
            label = stringResource(R.string.instruments_name)
        )
        ColorSwatches(
            colors = InstrumentColors,
            descriptions = InstrumentColors.indices.map {
                stringResource(R.string.instruments_color, it + 1)
            },
            selectedIndex = InstrumentColors.indexOfFirst { it.toArgb() == color },
            onSelect = { color = InstrumentColors[it].toArgb() }
        )
        if (instrument != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                TextButton(onClick = onSetDefault, enabled = !isDefault) {
                    Text(stringResource(R.string.instruments_set_default))
                }
                TextButton(onClick = onArchive) { Text(stringResource(R.string.instruments_archive)) }
            }
        }
    }
}
