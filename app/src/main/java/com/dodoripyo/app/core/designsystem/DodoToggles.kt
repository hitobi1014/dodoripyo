package com.dodoripyo.app.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R

private val TrackWidth = 48.dp
private val TrackHeight = 28.dp
private val ThumbSize = 20.dp
private val ThumbGap = 4.dp
private val CheckSize = 24.dp
private const val DISABLED_ALPHA = 0.4f

/** 켜고 끄는 스위치. 켜지면 손잡이의 마디선에 네온이 들어온다. 줄 전체가 눌리면 [onCheckedChange]를 null로 둔다. */
@Composable
fun DodoSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val track by animateColorAsState(if (checked) colors.primaryContainer else colors.surfaceVariant, label = "track")
    val border by animateColorAsState(if (checked) colors.primary else colors.outline, label = "border")
    val thumb by animateColorAsState(if (checked) colors.primary else colors.onSurfaceVariant, label = "thumb")
    val offset by animateDpAsState(
        if (checked) TrackWidth - ThumbSize - ThumbGap else ThumbGap,
        label = "thumbOffset"
    )
    val toggle = if (onCheckedChange == null) {
        Modifier
    } else {
        Modifier.minimumInteractiveComponentSize().toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = null,
            indication = null,
            onValueChange = onCheckedChange
        )
    }
    Box(modifier = modifier.then(toggle).alpha(if (enabled) 1f else DISABLED_ALPHA)) {
        val shape = RoundedCornerShape(DodoRadius.button)
        Box(
            modifier = Modifier
                .size(TrackWidth, TrackHeight)
                .background(track, shape)
                .border(1.dp, border, shape),
            contentAlignment = Alignment.CenterStart
        ) {
            val glow = if (checked) Modifier.neonGlow(colors.primary, DodoRadius.chip) else Modifier
            Row(
                modifier = Modifier
                    .offset { IntOffset(offset.roundToPx(), 0) }
                    .size(ThumbSize)
                    .then(glow)
                    .background(thumb, RoundedCornerShape(DodoRadius.chip)),
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 가는 줄과 굵은 줄, 도돌이표의 마디선.
                BarLine(1.5.dp, track)
                BarLine(3.dp, track)
            }
        }
    }
}

@Composable
private fun BarLine(width: Dp, color: Color) {
    Box(Modifier.width(width).height(10.dp).background(color))
}

/** 끝낸 것을 표시하는 동그란 체크. 세트의 완료 체크와 같은 모양이고, 누르는 일은 줄이 맡는다. */
@Composable
fun DodoCheck(checked: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val look = if (checked) {
        Modifier.background(colors.primary, CircleShape)
    } else {
        Modifier.border(2.dp, colors.outline, CircleShape)
    }
    Box(modifier = modifier.size(CheckSize).then(look), contentAlignment = Alignment.Center) {
        if (checked) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
