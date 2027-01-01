package com.dodoripyo.app.core.designsystem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

/** track 위에 [fraction]만큼 색을 채운 막대. 값이 바뀌면 이전 값에서 차오른다. 처음 그릴 때는 움직이지 않는다. */
@Composable
fun XpBar(fraction: Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val filled = animateFloatAsState(
        fraction.coerceIn(0f, 1f),
        tween(DodoMotion.FILL, easing = FastOutSlowInEasing),
        label = "xpBar"
    )
    XpBar({ filled.value }, modifier, color)
}

/** 얼마나 채울지를 부르는 쪽이 움직이는 막대. */
@Composable
fun XpBar(fraction: () -> Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(DodoSpacing.small)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(DodoRadius.bar))
    ) {
        Box(
            modifier = Modifier
                .layout { measurable, constraints ->
                    // 움직이는 동안 다시 그리지 않고 너비만 다시 잰다.
                    val width = (constraints.maxWidth * fraction().coerceIn(0f, 1f)).roundToInt()
                    val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                    layout(width, placeable.height) { placeable.place(0, 0) }
                }
                .neonGlow(color, DodoRadius.bar)
                .background(color, RoundedCornerShape(DodoRadius.bar))
        )
    }
}
