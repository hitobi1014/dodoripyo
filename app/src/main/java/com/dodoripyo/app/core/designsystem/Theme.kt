package com.dodoripyo.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// 1.0은 라이트 테마만. 다크는 이 토큰을 역할별로 묶어 두었으므로 나중에 darkColorScheme만 더하면 된다.
private val LightColorScheme = lightColorScheme(
    primary = Mint,
    onPrimary = OnMint,
    primaryContainer = MintSoft,
    onPrimaryContainer = MintDeep,
    secondary = Sand,
    secondaryContainer = SandSoft,
    onSecondaryContainer = SandText,
    background = Background,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    onSurfaceVariant = InkMuted,
    surfaceVariant = Track,
    outline = OutlineStrong,
    outlineVariant = Outline
)

@Composable
fun DODORIPYOTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
