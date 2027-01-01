package com.dodoripyo.app.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.BeatAccent

private const val MAX_PER_ROW = 8
private const val PULSE_SCALE = 1.06f
private const val PULSE_LIGHT = 0.35f

/**
 * 박마다 한 칸. 누르면 강 → 보통 → 무음으로 바뀐다. [current]는 지금 울리는 박.
 * 새 박이 울려 [beatCount]가 바뀔 때마다 지금 칸이 밝아졌다 가라앉는다. [beatMs]는 박 하나의 길이다.
 */
@Composable
fun BeatBoxes(
    accents: List<BeatAccent>,
    current: Int?,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    beatCount: Long = 0,
    beatMs: Int = 0
) {
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(beatCount, current == null) {
        if (current == null) {
            pulse.snapTo(0f)
        } else {
            pulse.snapTo(1f)
            pulse.animateTo(0f, tween(beatPulseMs(beatMs), easing = LinearOutSlowInEasing))
        }
    }
    // 박이 많으면 칸이 좁아지므로 두 줄로 나눈다.
    val perRow = if (accents.size > MAX_PER_ROW) (accents.size + 1) / 2 else accents.size
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        accents.indices.chunked(perRow).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
            ) {
                row.forEach { beat ->
                    val isCurrent = beat == current
                    BeatBox(
                        beat = beat,
                        accent = accents[beat],
                        isCurrent = isCurrent,
                        pulse = { if (isCurrent) pulse.value else 0f },
                        modifier = Modifier.weight(1f).height(height).zIndex(if (isCurrent) 1f else 0f)
                    ) { onTap(beat) }
                }
                // 둘째 줄의 빈 자리를 채워 칸 너비를 맞춘다.
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BeatBox(
    beat: Int,
    accent: BeatAccent,
    isCurrent: Boolean,
    pulse: () -> Float,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(
        R.string.metronome_beat_description,
        beat + 1,
        stringResource(
            when (accent) {
                BeatAccent.ACCENT -> R.string.metronome_accent_strong
                BeatAccent.NORMAL -> R.string.metronome_accent_normal
                BeatAccent.MUTE -> R.string.metronome_accent_mute
            }
        )
    )
    val border = when {
        isCurrent -> BorderStroke(3.dp, colors.onSurface)
        accent == BeatAccent.MUTE -> null
        accent == BeatAccent.ACCENT -> BorderStroke(1.dp, colors.primary)
        else -> BorderStroke(1.dp, colors.outline)
    }
    Surface(
        onClick = onClick,
        modifier = modifier
            .graphicsLayer {
                val scale = 1f + (PULSE_SCALE - 1f) * pulse()
                scaleX = scale
                scaleY = scale
            }
            .then(if (isCurrent) Modifier.neonGlow(colors.primary) else Modifier)
            .then(if (accent == BeatAccent.MUTE && !isCurrent) Modifier.dashedBorder(colors.outline) else Modifier)
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(DodoRadius.button),
        color = when (accent) {
            BeatAccent.ACCENT -> colors.primary
            BeatAccent.NORMAL -> colors.surface
            BeatAccent.MUTE -> colors.background
        },
        contentColor = when (accent) {
            BeatAccent.ACCENT -> colors.onPrimary
            BeatAccent.NORMAL -> colors.onSurface
            BeatAccent.MUTE -> colors.onSurfaceVariant
        },
        border = border
    ) {
        Box(
            modifier = Modifier.drawBehind { drawRect(colors.onSurface, alpha = PULSE_LIGHT * pulse()) },
            contentAlignment = Alignment.Center
        ) {
            Text(text = (beat + 1).toString(), style = MaterialTheme.typography.titleSmall)
        }
    }
}

private fun Modifier.dashedBorder(color: Color) = drawBehind {
    val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(DodoRadius.button.toPx()),
        style = Stroke(width = 1.dp.toPx(), pathEffect = dash)
    )
}
