package com.dodoripyo.app.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** 한 화면 안에서 모드를 바꾸는 가로 세그먼트. */
@Composable
fun <T> DodoSegments(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = modifier, color = colors.surfaceVariant, shape = RoundedCornerShape(DodoRadius.button)) {
        // 고른 칸의 바탕이 옆 칸으로 미끄러진다.
        val index = animateFloatAsState(
            options.indexOfFirst { it.first == selected }.coerceAtLeast(0).toFloat(),
            DodoMotion.base(),
            label = "segment"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DodoSpacing.tiny)
                .drawBehind {
                    val width = size.width / options.size
                    drawRoundRect(
                        color = colors.surface,
                        topLeft = Offset(index.value * width, 0f),
                        size = Size(width, size.height),
                        cornerRadius = CornerRadius(DodoRadius.button.toPx())
                    )
                }
        ) {
            options.forEach { (option, label) ->
                val isSelected = option == selected
                val ink by animateColorAsState(
                    if (isSelected) colors.primary else colors.onSurfaceVariant,
                    DodoMotion.quick(),
                    label = "segmentInk"
                )
                Surface(
                    selected = isSelected,
                    onClick = { onSelect(option) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(DodoRadius.button),
                    color = Color.Transparent,
                    contentColor = ink
                ) {
                    Box(modifier = Modifier.heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
                        Text(text = label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
