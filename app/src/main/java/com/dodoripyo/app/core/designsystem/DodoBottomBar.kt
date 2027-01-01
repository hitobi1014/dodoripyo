package com.dodoripyo.app.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight

data class DodoBottomBarItem(
    val label: String,
    @param:DrawableRes val iconRes: Int,
    @param:DrawableRes val selectedIconRes: Int,
    val selected: Boolean,
    val onClick: () -> Unit
)

private const val POP_SCALE = 1.12f
private const val POP_MS = 180

/** 하단 탭. 선택 탭은 채운 아이콘 + accent + Bold, 나머지는 선 아이콘 + inkMuted. */
@Composable
fun DodoBottomBar(items: List<DodoBottomBarItem>) {
    NavigationBar(
        modifier = Modifier.coachTarget(CoachTarget.BOTTOM_BAR),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        items.forEach { item ->
            NavigationBarItem(
                selected = item.selected,
                onClick = item.onClick,
                icon = {
                    val iconRes = if (item.selected) item.selectedIconRes else item.iconRes
                    Icon(
                        painterResource(iconRes),
                        contentDescription = null,
                        modifier = Modifier.popWhen(item.selected)
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = Color.Transparent
                )
            )
        }
    }
}

/** 켜지는 순간 한 번 톡 커졌다 돌아온다. 처음 그릴 때는 움직이지 않는다. */
@Composable
private fun Modifier.popWhen(isOn: Boolean): Modifier {
    val scale = remember { Animatable(1f) }
    val drawn = remember { booleanArrayOf(isOn) }
    LaunchedEffect(isOn) {
        if (isOn && !drawn[0]) {
            scale.animateTo(
                1f,
                keyframes {
                    durationMillis = POP_MS
                    POP_SCALE at POP_MS / 2
                }
            )
        } else {
            scale.snapTo(1f)
        }
        drawn[0] = isOn
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
