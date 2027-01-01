package com.dodoripyo.app.core.designsystem

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.audio.IN_TUNE_CENTS

private const val MAX_CENTS = 50f

/**
 * ±50센트 바늘 게이지. 가운데 ±10센트가 맞은 구간이다.
 * 음이 맞아 [joy]가 0에서 1로 가는 동안 가운데 구간이 한 번 번진다.
 * [isCompact]면 높이를 줄이고 눈금 숫자를 뺀다.
 * [cents]가 null이면 바늘을 그리지 않는다. 맞으면 accent와 번짐, 어긋나면 offPitch 색이다.
 */
@Composable
internal fun TunerGauge(
    cents: Float?,
    isInTune: Boolean,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    joy: () -> Float = { 1f }
) {
    val height = if (isCompact) 32.dp else 64.dp
    val position by animateFloatAsState(
        targetValue = (cents ?: 0f).coerceIn(-MAX_CENTS, MAX_CENTS),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tunerNeedle"
    )
    val colors = MaterialTheme.colorScheme
    val needle = if (isInTune) colors.primary else OffPitch
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
            // 양 끝에서도 바늘과 번짐이 잘리지 않게 안쪽에 그린다.
            val inset = 8.dp.toPx()
            val half = (size.width - inset * 2) / 2
            fun x(value: Float) = center.x + half * value / MAX_CENTS
            bar(colors.surfaceVariant, x(-MAX_CENTS), x(MAX_CENTS), 4.dp)
            val zone = IN_TUNE_CENTS.toFloat()
            val spread = joy()
            if (spread < 1f) {
                val grow = 1f + spread
                bar(
                    colors.primary.copy(alpha = 0.6f * (1f - spread)),
                    x(-zone * grow),
                    x(zone * grow),
                    12.dp * (1f + spread * 3)
                )
            }
            bar(colors.primaryContainer, x(-zone), x(zone), 12.dp)
            needle(colors.primary, center.x, 2.dp, height * 0.75f)
            if (cents != null) {
                if (isInTune) {
                    needle(needle.copy(alpha = 0.12f), x(position), 18.dp, height)
                    needle(needle.copy(alpha = 0.22f), x(position), 11.dp, height)
                }
                needle(needle, x(position), 6.dp, height)
            }
        }
        if (isCompact) return@Column
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(R.string.tuner_gauge_min, R.string.tuner_gauge_center, R.string.tuner_gauge_max).forEach {
                Text(
                    text = numberText(stringResource(it)),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

private fun DrawScope.bar(color: Color, from: Float, to: Float, thickness: Dp) {
    val height = thickness.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(from, center.y - height / 2),
        size = Size(to - from, height),
        cornerRadius = CornerRadius(DodoRadius.bar.toPx())
    )
}

private fun DrawScope.needle(color: Color, x: Float, width: Dp, height: Dp) {
    val w = width.toPx()
    val h = height.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(x - w / 2, center.y - h / 2),
        size = Size(w, h),
        cornerRadius = CornerRadius(DodoRadius.bar.toPx())
    )
}
