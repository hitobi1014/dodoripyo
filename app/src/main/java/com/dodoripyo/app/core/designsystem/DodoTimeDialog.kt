package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import java.time.LocalTime
import kotlinx.coroutines.launch

private const val HALF_DAY = 12
private const val MINUTES = 60

/** 위아래로 보이는 이웃 값의 수. */
private const val NEIGHBORS = 2
private val RowHeight = 44.dp

/** 시각을 고르는 창. 오전·오후, 시, 분을 위아래로 굴리거나 눌러서 맞춘다. */
@Composable
fun DodoTimeDialog(time: LocalTime, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    var half by rememberSaveable { mutableIntStateOf(time.hour / HALF_DAY) }
    var hour by rememberSaveable { mutableIntStateOf(time.hour % HALF_DAY) }
    var minute by rememberSaveable { mutableIntStateOf(time.minute) }
    DodoDialog(
        onDismiss = onDismiss,
        title = null,
        confirm = DodoDialogAction(
            text = stringResource(R.string.saved_done),
            onClick = {
                onPick(LocalTime.of(half * HALF_DAY + hour, minute))
                onDismiss()
            }
        ),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss)
    ) {
        val colors = MaterialTheme.colorScheme
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            // 가운데 줄이 고른 값이다.
            Surface(
                modifier = Modifier.fillMaxWidth().height(RowHeight),
                shape = RoundedCornerShape(DodoRadius.button),
                color = colors.primaryContainer,
                border = BorderStroke(1.dp, colors.primary)
            ) {}
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                val halves = listOf(stringResource(R.string.time_am), stringResource(R.string.time_pm))
                // 0시와 12시는 12로 적는다.
                val hours = List(HALF_DAY) { if (it == 0) HALF_DAY.toString() else it.toString() }
                val minutes = List(MINUTES) { it.toString().padStart(2, '0') }
                val wheel = Modifier.weight(1f)
                Wheel(stringResource(R.string.time_half), halves, half, { half = it }, wheel)
                Wheel(stringResource(R.string.time_hour), hours, hour, { hour = it }, wheel)
                Wheel(stringResource(R.string.time_minute), minutes, minute, { minute = it }, wheel)
            }
        }
    }
}

@Composable
private fun Wheel(name: String, values: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selected)
    val scope = rememberCoroutineScope()
    val rowPx = with(LocalDensity.current) { RowHeight.toPx() }
    val center by remember {
        derivedStateOf {
            val next = if (state.firstVisibleItemScrollOffset > rowPx / 2) 1 else 0
            (state.firstVisibleItemIndex + next).coerceIn(values.indices)
        }
    }
    val currentOnSelect by rememberUpdatedState(onSelect)
    LaunchedEffect(state) { snapshotFlow { center }.collect { currentOnSelect(it) } }
    LazyColumn(
        state = state,
        modifier = modifier.height(RowHeight * (NEIGHBORS * 2 + 1)).semantics { contentDescription = name },
        contentPadding = PaddingValues(vertical = RowHeight * NEIGHBORS),
        flingBehavior = rememberSnapFlingBehavior(state),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(values.size) { index ->
            val isCenter = index == center
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(RowHeight)
                    .clickable(interactionSource = null, indication = null) {
                        scope.launch { state.animateScrollToItem(index) }
                    }
                    .semantics { this.selected = isCenter },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = numberText(values[index]),
                    style = if (isCenter) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                    color = if (isCenter) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
