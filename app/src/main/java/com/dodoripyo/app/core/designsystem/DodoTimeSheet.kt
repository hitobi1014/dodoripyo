package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.common.formatClockInput
import com.dodoripyo.app.core.common.parseClockInput
import com.dodoripyo.app.core.common.toClockInput
import java.time.LocalTime

private const val NOON = 12
private val HalfWidth = 72.dp
private val HalfHeight = 48.dp

/**
 * 시각을 키보드로 입력하는 창. 아래에서 올라와 키보드 바로 위에 붙는다.
 * 왼쪽에서 오전·오후를 고르고 오른쪽 큰 칸에 친다. 버튼에 정해질 시각을 그대로 적는다.
 */
@Composable
fun DodoTimeSheet(title: String, time: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(time.toClockInput()) }
    var isPmPicked by rememberSaveable { mutableStateOf(time.hour >= NOON) }
    val value = parseClockInput(text, isPmPicked)
    // 19:30처럼 적으면 오후가 저절로 켜진다.
    val isPm = value?.let { it.hour >= NOON } ?: isPmPicked
    val confirm = {
        if (value != null) {
            onPick(value)
            onDismiss()
        }
    }
    val pickHalf = { pm: Boolean ->
        isPmPicked = pm
        // 24시간제로 적은 뒤 반대쪽을 누르면 12시간제로 바꿔 적어 누른 대로 되게 한다.
        value?.let { text = it.toClockInput() }
    }
    val focusRequester = remember { FocusRequester() }

    DodoSheet(onDismiss = onDismiss) {
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
        Column(
            modifier = Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = DodoSpacing.screen, end = DodoSpacing.screen, bottom = DodoSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                    HalfButton(stringResource(R.string.time_am), isSelected = !isPm) { pickHalf(false) }
                    HalfButton(stringResource(R.string.time_pm), isSelected = isPm) { pickHalf(true) }
                }
                DodoNumberField(
                    value = text,
                    onValueChange = { text = formatClockInput(it) },
                    label = title,
                    style = NumberInputStyle,
                    minHeight = HalfHeight * 2 + DodoSpacing.small,
                    isError = value == null && text.isNotEmpty(),
                    onDone = confirm,
                    modifier = Modifier.weight(1f).focusRequester(focusRequester)
                )
            }
            Text(
                text = stringResource(
                    if (value == null && text.isNotEmpty()) R.string.time_input_error else R.string.time_input_hint
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (value == null && text.isNotEmpty()) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            DodoButton(
                onClick = confirm,
                enabled = value != null,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text(
                    value?.let { stringResource(R.string.time_input_confirm, timeText(it)) }
                        ?: stringResource(R.string.saved_done)
                )
            }
        }
    }
}

@Composable
private fun HalfButton(label: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier.size(HalfWidth, HalfHeight),
        shape = RoundedCornerShape(DodoRadius.button),
        color = if (isSelected) colors.primaryContainer else colors.surface,
        contentColor = if (isSelected) colors.primary else colors.onSurfaceVariant,
        border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outline)
    ) {
        Box(contentAlignment = Alignment.Center) { Text(text = label, style = MaterialTheme.typography.titleSmall) }
    }
}
