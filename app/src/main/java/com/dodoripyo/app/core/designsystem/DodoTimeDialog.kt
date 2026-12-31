package com.dodoripyo.app.core.designsystem

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.dodoripyo.app.R
import java.time.LocalTime

/** 시각을 고르는 창. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DodoTimeDialog(time: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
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
