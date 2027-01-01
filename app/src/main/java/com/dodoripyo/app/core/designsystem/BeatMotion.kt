package com.dodoripyo.app.core.designsystem

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R

private const val MAX_PULSE_MS = 180
private const val PULSE_SHARE = 0.6f

/** 박 칸이 가라앉는 시간. 다음 박이 오기 전에 끝난다. */
internal fun beatPulseMs(beatMs: Int): Int = (beatMs * PULSE_SHARE).toInt().coerceIn(0, MAX_PULSE_MS)

/** 200 BPM보다 빠르면 오가는 빛이 어지럽다. */
private const val MIN_SWING_MS = 300

internal fun canSwing(beatMs: Int): Boolean = beatMs >= MIN_SWING_MS

/** [count]번째 박이 울릴 때 빛이 있는 끝. 0은 왼쪽, 1은 오른쪽. */
internal fun swingEnd(count: Long): Float = if (count % 2 == 0L) 1f else 0f

// 메트로놈 추처럼 끝에서 느려지고 가운데서 빠르다.
private val Swing = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)
private val SwingDrop = 8.dp

/**
 * 박 칸 아래에서 좌우로 오가는 빛. 끝에 닿을 때 박이 울린다.
 * 박이 들릴 때마다([beatCount]) 그 끝에서 새로 출발하므로 오차가 쌓이지 않는다.
 * 자리를 차지하지 않고 아래 여백에 그린다.
 */
@Composable
fun BeatSwing(isPlaying: Boolean, beatCount: Long, beatMs: Int) {
    if (!isPlaying || beatCount == 0L || !canSwing(beatMs) || !isMotionEnabled()) return
    val position = remember { Animatable(swingEnd(beatCount)) }
    LaunchedEffect(beatCount) {
        val end = swingEnd(beatCount)
        position.snapTo(end)
        position.animateTo(1f - end, tween(beatMs, easing = Swing))
    }
    val colors = MaterialTheme.colorScheme
    Spacer(
        Modifier.fillMaxWidth().drawBehind {
            val y = SwingDrop.toPx()
            val inset = 4.dp.toPx()
            val x = inset + (size.width - inset * 2) * position.value
            drawLine(colors.outlineVariant, Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), StrokeCap.Round)
            drawCircle(colors.primary, radius = 8.dp.toPx(), center = Offset(x, y), alpha = 0.25f)
            drawCircle(colors.primary, radius = 4.dp.toPx(), center = Offset(x, y))
        }
    )
}

private const val ICON_MS = 150

/** 재생과 정지가 겹쳐 바뀌는 그림. 이름은 버튼이 알린다. */
@Composable
fun PlayStopIcon(isPlaying: Boolean, size: Dp = 24.dp) {
    Crossfade(targetState = isPlaying, animationSpec = tween(ICON_MS), label = "playStop") { playing ->
        Icon(
            painterResource(if (playing) R.drawable.ic_stop else R.drawable.ic_play),
            contentDescription = null,
            modifier = Modifier.size(size)
        )
    }
}

private const val RING_MS = 300
private val RingReach = 12.dp

/** 버튼을 누를 때마다 [play]하면 테두리 물결이 한 번 퍼진다. */
class TapRing internal constructor() {
    internal var taps by mutableIntStateOf(0)
        private set
    internal val spread = Animatable(1f)

    fun play() {
        taps++
    }
}

@Composable
fun rememberTapRing(): TapRing {
    val ring = remember { TapRing() }
    LaunchedEffect(ring.taps) {
        if (ring.taps == 0) return@LaunchedEffect
        ring.spread.snapTo(0f)
        ring.spread.animateTo(1f, tween(RING_MS))
    }
    return ring
}

@Composable
fun Modifier.tapRing(ring: TapRing): Modifier {
    val color = MaterialTheme.colorScheme.primary
    return drawBehind {
        val spread = ring.spread.value
        if (spread >= 1f) return@drawBehind
        val reach = RingReach.toPx() * spread
        drawRoundRect(
            color = color,
            topLeft = Offset(-reach, -reach),
            size = Size(size.width + reach * 2, size.height + reach * 2),
            cornerRadius = CornerRadius(DodoRadius.button.toPx() + reach),
            style = Stroke(2.dp.toPx()),
            alpha = 1f - spread
        )
    }
}
