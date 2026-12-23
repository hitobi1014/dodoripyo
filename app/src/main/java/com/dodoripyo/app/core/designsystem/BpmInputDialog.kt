package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.MetronomeSettings

/** 입력한 글자가 범위 안의 BPM이면 그 값, 아니면 null. */
internal fun parseBpm(text: String): Int? =
    text.toIntOrNull()?.takeIf { it in MetronomeSettings.MIN_BPM..MetronomeSettings.MAX_BPM }

/** BPM을 숫자로 입력하는 창. 지금 값을 모두 선택해 두어 바로 새 값을 쓸 수 있다. */
@Composable
internal fun BpmInputDialog(bpm: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(bpm.toString(), TextRange(0, bpm.toString().length)))
    }
    val value = parseBpm(input.text)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.metronome_bpm_input_title)) },
        text = {
            OutlinedTextField(
                shape = MaterialTheme.shapes.medium,
                value = input,
                onValueChange = { new ->
                    if (new.text.length <= 3 && new.text.all { it.isDigit() }) input = new
                },
                singleLine = true,
                isError = value == null,
                supportingText = {
                    Text(
                        stringResource(
                            R.string.metronome_bpm_input_range,
                            MetronomeSettings.MIN_BPM,
                            MetronomeSettings.MAX_BPM
                        )
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { value?.let(onConfirm) }),
                modifier = Modifier.focusRequester(focusRequester)
            )
        },
        confirmButton = {
            TextButton(onClick = { value?.let(onConfirm) }, enabled = value != null) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
