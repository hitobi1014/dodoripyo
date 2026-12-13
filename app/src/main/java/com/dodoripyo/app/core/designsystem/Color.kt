package com.dodoripyo.app.core.designsystem

import androidx.compose.ui.graphics.Color

// docs/ui-guide.md 2. 색 토큰
val Mint = Color(0xFF1F7F6D)
val OnMint = Color(0xFFFFFFFF)
val MintDeep = Color(0xFF17604F)
val MintSoft = Color(0xFFD3EDE5)
val Sand = Color(0xFFB5803A)
val SandSoft = Color(0xFFF3E6D3)
val SandText = Color(0xFF7A4E14)
val Background = Color(0xFFF2F8F5)
val Surface = Color(0xFFFFFFFF)
val Ink = Color(0xFF1E2A27)
val InkMuted = Color(0xFF56665F)
val Outline = Color(0xFFDCE9E3)
val OutlineStrong = Color(0xFFC9DCD4)
val Track = Color(0xFFE3EEE9)

// Material3 역할에 없는 커스텀 색
val WarnBg = Color(0xFFFDF0DC)
val WarnText = Color(0xFF6B4510)
val OffPitch = Color(0xFFC0662F)

// 연습 잔디 5단계 (0분, 1–14, 15–29, 30–59, 60분 이상)
val GrassLevels = listOf(
    Color(0xFFE3EDE9),
    Color(0xFFBCE3D7),
    Color(0xFF7CCAB6),
    Color(0xFF2E9E88),
    Color(0xFF1A6556)
)

/** 사용자가 악기에 고르는 색. 첫 두 개가 기본 팔레트다. */
val InstrumentColors = listOf(
    Mint,
    Sand,
    Color(0xFFC0662F),
    Color(0xFF3F6FA8),
    Color(0xFF8A5A9E),
    Color(0xFFB8506B)
)
