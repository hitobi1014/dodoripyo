package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val BarHeight = 26.dp
private val BarWidth = 6.dp
private val TrackHeight = 4.dp

/** 값을 밀어서 고르는 막대. 가는 선 위의 세로 막대(마디선)를 끈다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DodoSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    val colors = MaterialTheme.colorScheme
    val active = if (enabled) colors.primary else colors.outline
    val shape = RoundedCornerShape(DodoRadius.bar)
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        thumb = {
            val glow = if (enabled) Modifier.neonGlow(active, DodoRadius.bar) else Modifier
            Box(Modifier.size(BarWidth, BarHeight).then(glow).background(active, shape))
        },
        track = { state ->
            val range = state.valueRange
            val fraction = (state.value - range.start) / (range.endInclusive - range.start)
            Box(Modifier.fillMaxWidth().height(TrackHeight).background(colors.surfaceVariant, shape)) {
                Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(active, shape))
            }
        }
    )
}
