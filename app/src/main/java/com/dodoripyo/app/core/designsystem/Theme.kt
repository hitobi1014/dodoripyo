package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 다크 전용. 휴대폰의 라이트/다크 설정을 따르지 않는다.
private fun colorScheme(accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = OnAccent,
    primaryContainer = softOf(accent),
    onPrimaryContainer = accent,
    secondary = Sand,
    onSecondary = OnAccent,
    secondaryContainer = softOf(accent),
    onSecondaryContainer = accent,
    tertiary = accent,
    onTertiary = OnAccent,
    tertiaryContainer = softOf(accent),
    onTertiaryContainer = accent,
    background = Background,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    onSurfaceVariant = InkMuted,
    surfaceVariant = Track,
    surfaceTint = Surface,
    surfaceContainerLowest = Background,
    surfaceContainerLow = SurfaceHigh,
    surfaceContainer = SurfaceHigh,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHigh,
    error = Danger,
    onError = OnAccent,
    outline = OutlineStrong,
    outlineVariant = Outline
)

private val DodoShapes = Shapes(
    extraSmall = RoundedCornerShape(DodoRadius.chip),
    small = RoundedCornerShape(DodoRadius.chip),
    medium = RoundedCornerShape(DodoRadius.card),
    large = RoundedCornerShape(DodoRadius.card),
    extraLarge = RoundedCornerShape(DodoRadius.card)
)

@Composable
fun DODORIPYOTheme(accent: Color = NeonMint, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colorScheme(accent),
        typography = Typography,
        shapes = DodoShapes,
        content = content
    )
}
