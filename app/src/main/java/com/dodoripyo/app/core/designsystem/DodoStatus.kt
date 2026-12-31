package com.dodoripyo.app.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R

private const val BEATS = 4
private const val BEAT_MS = 220
private const val REST_ALPHA = 0.25f

/** 기다리는 동안의 표시. 메트로놈처럼 네 박이 차례로 켜진다. */
@Composable
fun DodoLoading(modifier: Modifier = Modifier, size: Dp = 16.dp, color: Color = MaterialTheme.colorScheme.primary) {
    val transition = rememberInfiniteTransition(label = "loading")
    Row(
        modifier = modifier.progressSemantics().height(size),
        horizontalArrangement = Arrangement.spacedBy(size / 8)
    ) {
        repeat(BEATS) { beat ->
            val alpha by transition.animateFloat(
                initialValue = 1f,
                targetValue = REST_ALPHA,
                animationSpec = infiniteRepeatable(
                    tween(BEAT_MS * BEATS),
                    RepeatMode.Restart,
                    StartOffset(BEAT_MS * beat)
                ),
                label = "beat"
            )
            Box(
                Modifier
                    .size(width = size / 4, height = size)
                    .graphicsLayer { this.alpha = alpha }
                    .background(color, RoundedCornerShape(DodoRadius.bar))
            )
        }
    }
}

/** 화면 아래에 잠깐 뜨는 알림 줄. */
@Composable
fun DodoSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier = modifier) { data ->
        val colors = MaterialTheme.colorScheme
        Surface(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.screen),
            shape = RoundedCornerShape(DodoRadius.card),
            color = colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                Box(Modifier.width(4.dp).fillMaxHeight().background(colors.primary))
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(DodoSpacing.card).align(Alignment.CenterVertically)
                )
            }
        }
    }
}

/** 목록 오른쪽 아래에 떠 있는 추가 버튼. */
@Composable
fun DodoFloatingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int = R.drawable.ic_add
) {
    val colors = MaterialTheme.colorScheme
    ExtendedFloatingActionButton(
        onClick = onClick,
        // 확장 버튼은 글자의 접근성 정보를 지우므로 아이콘에 이름을 준다.
        icon = { Icon(painterResource(icon), text, tint = LocalContentColor.current) },
        text = { Text(text) },
        shape = RoundedCornerShape(DodoRadius.button),
        containerColor = colors.primary,
        contentColor = colors.onPrimary,
        modifier = modifier.neonGlow(colors.primary)
    )
}
