package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import com.dodoripyo.app.R
import com.dodoripyo.app.core.common.formatClockInput
import com.dodoripyo.app.core.common.parseClockInput
import com.dodoripyo.app.core.common.toClockInput
import java.time.LocalTime

private const val NOON = 12

/** 시각을 키보드로 입력하는 창. 지금 값을 모두 선택해 두어 바로 새 값을 쓸 수 있다. */
@Composable
fun DodoTimeDialog(time: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        val text = time.toClockInput()
        mutableStateOf(TextFieldValue(text, TextRange(0, text.length)))
    }
    var isPmPicked by rememberSaveable { mutableStateOf(time.hour >= NOON) }
    val value = parseClockInput(input.text, isPmPicked)
    // 19:30처럼 적으면 오후가 저절로 켜진다.
    val isPm = value?.let { it.hour >= NOON } ?: isPmPicked
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    val confirm = {
        if (value != null) {
            onPick(value)
            onDismiss()
        }
    }
    val pickHalf = { pm: Boolean ->
        isPmPicked = pm
        // 24시간제로 적은 뒤 반대쪽을 누르면 12시간제로 바꿔 적어 누른 대로 되게 한다.
        value?.toClockInput()?.let { input = TextFieldValue(it, TextRange(it.length)) }
    }

    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.time_input_title),
        confirm = DodoDialogAction(stringResource(R.string.saved_done), confirm, enabled = value != null),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DodoChip(stringResource(R.string.time_am), isSelected = !isPm, onClick = { pickHalf(false) })
            DodoChip(stringResource(R.string.time_pm), isSelected = isPm, onClick = { pickHalf(true) })
            val description = stringResource(R.string.time_input_title)
            OutlinedTextField(
                value = input,
                onValueChange = { new ->
                    val text = formatClockInput(new.text)
                    // 콜론이 붙으면 커서를 끝에 둔다.
                    input = if (text == new.text) new else TextFieldValue(text, TextRange(text.length))
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                colors = dodoFieldColors(),
                textStyle = MaterialTheme.typography.titleLarge,
                isError = value == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { confirm() }),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .semantics { contentDescription = description }
            )
        }
        Text(
            text = stringResource(if (value == null) R.string.time_input_error else R.string.time_input_hint),
            style = MaterialTheme.typography.bodySmall,
            color = if (value == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
