package com.dodoripyo.app.core.designsystem

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle

/** 숫자가 지나가는 거리. 글자 높이에 대한 비율이다. */
private const val TRAVEL = 0.5f

/**
 * 오르면 위로, 내리면 아래로 굴러가는 숫자. 슬라이더를 끌거나 빠르게 이어 누르면 바로 바뀐다.
 * 낭독기는 바뀐 값만 읽는다.
 */
@Composable
fun RollingNumber(
    value: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    format: @Composable (Int) -> AnnotatedString = { numberText(it.toString()) }
) {
    val gate = remember { RollGate(value) }
    gate.update(value, SystemClock.uptimeMillis())
    // 값이 바뀐 프레임부터 움직임의 처음 모습으로 그린다.
    val roll = remember(value) { Animatable(if (gate.isRolling) 0f else 1f) }
    LaunchedEffect(roll) { roll.animateTo(1f, tween(DodoMotion.ROLL)) }
    val isMoving by remember(roll) { derivedStateOf { roll.value < 1f } }
    val direction = if (value >= gate.from) 1f else -1f
    val label = format(value)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.clearAndSetSemantics { text = label }) {
            Text(
                text = label,
                style = style,
                color = color,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer {
                    translationY = (1f - roll.value) * direction * size.height * TRAVEL
                    alpha = roll.value
                }
            )
            if (isMoving) {
                Text(
                    text = format(gate.from),
                    style = style,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .matchParentSize()
                        // 자릿수가 달라도 잘리지 않는다.
                        .wrapContentSize(unbounded = true)
                        .graphicsLayer {
                            translationY = -roll.value * direction * size.height * TRAVEL
                            alpha = 1f - roll.value
                        }
                )
            }
        }
    }
}

/** 이번에 바뀐 숫자를 굴릴지 정한다. 앞의 변화와 너무 가까우면 굴리지 않는다. */
internal class RollGate(private var current: Int) {
    private var changedAt: Long? = null

    /** 바뀌기 전의 값. */
    var from = current
        private set
    var isRolling = false
        private set

    fun update(value: Int, now: Long) {
        if (value == current) return
        isRolling = changedAt.let { it == null || now - it >= REPEAT_MS }
        changedAt = now
        from = current
        current = value
    }

    private companion object {
        const val REPEAT_MS = 300L
    }
}
