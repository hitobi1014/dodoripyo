package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** track 위에 [fraction]만큼 색을 채운 막대. */
@Composable
fun XpBar(fraction: Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(DodoSpacing.small)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(DodoRadius.bar))
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(
                fraction.coerceIn(0f, 1f)
            ).fillMaxHeight().neonGlow(color, DodoRadius.bar).background(color, RoundedCornerShape(DodoRadius.bar))
        )
    }
}
