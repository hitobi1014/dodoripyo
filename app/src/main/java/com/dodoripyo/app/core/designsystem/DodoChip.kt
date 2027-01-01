package com.dodoripyo.app.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

private val ChipHeight = 40.dp
private const val DISABLED_ALPHA = 0.4f

/** 나란히 놓고 고르는 칩. 켜지면 옅은 강조 바탕과 테두리로 바뀐다. 앞에 [icon]이나 색 점([dot])을 둘 수 있다. */
@Composable
fun DodoChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes icon: Int? = null,
    dot: Color? = null
) {
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val onTap = rememberToggleHaptic(isSelected)
    val container by animateColorAsState(
        if (isSelected) colors.primaryContainer else colors.surfaceContainerHigh,
        DodoMotion.quick(),
        label = "chip"
    )
    val ink by animateColorAsState(
        if (isSelected) colors.primary else colors.onSurface,
        DodoMotion.quick(),
        label = "chipInk"
    )
    val border by animateColorAsState(
        if (isSelected) colors.primary else colors.outline,
        DodoMotion.quick(),
        label = "chipBorder"
    )
    Surface(
        selected = isSelected,
        onClick = {
            onTap()
            onClick()
        },
        modifier = modifier.pressScale(source).alpha(if (enabled) 1f else DISABLED_ALPHA),
        enabled = enabled,
        shape = RoundedCornerShape(DodoRadius.button),
        color = container,
        contentColor = ink,
        border = BorderStroke(1.dp, border),
        interactionSource = source
    ) {
        Row(
            modifier = Modifier.heightIn(min = ChipHeight).padding(horizontal = DodoSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon?.let { Icon(painterResource(it), contentDescription = null, modifier = Modifier.size(18.dp)) }
            dot?.let { Box(Modifier.size(10.dp).background(it, CircleShape)) }
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
