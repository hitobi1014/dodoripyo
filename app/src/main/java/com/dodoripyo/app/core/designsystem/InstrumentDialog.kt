package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.InstrumentKey

/**
 * 악기 직접 등록([instrument]가 null)·수정 창. 새 악기는 [initialName]과 [initialColor]로 시작한다.
 * 새 악기의 조는 직접 고르기 전까지 이름을 따르고, 모르는 이름이면 C다.
 */
@Composable
fun InstrumentDialog(
    instrument: Instrument?,
    onSave: (name: String, color: Int, key: InstrumentKey) -> Unit,
    onDismiss: () -> Unit,
    isDefault: Boolean = false,
    onSetDefault: () -> Unit = {},
    onArchive: () -> Unit = {},
    onDelete: () -> Unit = {},
    initialName: String = "",
    initialColor: Color = InstrumentColors.first()
) {
    var name by rememberSaveable(instrument?.id) { mutableStateOf(instrument?.name ?: initialName) }
    var color by rememberSaveable(instrument?.id) {
        mutableIntStateOf((instrument?.let { instrumentColor(it.color) } ?: initialColor).toArgb())
    }
    var pickedKey by rememberSaveable(instrument?.id) { mutableStateOf<InstrumentKey?>(null) }
    val savedKey = instrument.resolvedKey()
    val key = pickedKey ?: if (instrument == null) instrumentKeyOf(name, instrumentKeyNames()) else savedKey
    val title = if (instrument == null) R.string.instruments_custom else R.string.instruments_edit

    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(title),
        confirm = DodoDialogAction(
            text = stringResource(R.string.save),
            onClick = { onSave(name, color, key) },
            enabled = name.isNotBlank()
        ),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss)
    ) {
        DodoTextField(
            value = name,
            onValueChange = { name = it },
            label = stringResource(R.string.instruments_name)
        )
        Column {
            DodoSelectRow(stringResource(R.string.tuner_key), key, instrumentKeyOptions(), { pickedKey = it })
            Caption(stringResource(R.string.instruments_key_hint))
        }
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
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.instruments_delete), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
