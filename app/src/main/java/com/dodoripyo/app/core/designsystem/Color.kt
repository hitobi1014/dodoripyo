package com.dodoripyo.app.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import com.dodoripyo.app.domain.model.AccentColor

// docs/ui-guide.md 2. 색 토큰
val NeonMint = Color(0xFF3DF5B0)
val OnAccent = Color(0xFF0E1012)
val Sand = Color(0xFFE0B070)
val SandSoft = Color(0xFF2E2618)
val Background = Color(0xFF0E1012)
val Surface = Color(0xFF171A1E)
val SurfaceHigh = Color(0xFF1F2429)
val Ink = Color(0xFFECEEF1)
val InkMuted = Color(0xFF8D949E)
val Outline = Color(0xFF272C32)
val OutlineStrong = Color(0xFF3A414A)
val Track = Color(0xFF272C32)

// Material3 역할에 없는 커스텀 색
val WarnBg = Color(0xFF2E2410)
val WarnText = Color(0xFFFFC861)
val Danger = Color(0xFFFF6464)
val OffPitch = Color(0xFFFF8A4C)

// 레벨 캐릭터. 어두운 악기도 보이게 밝은 칸 위에 그리고, 강조 색을 바꿔도 그대로다.
val LevelTile = Color(0xFFEAF6F1)
val LevelInk = Color(0xFF2A3B36)
val LevelCheek = Color(0xBFF49A8C)
val LevelMouth = Color(0xFFB5483C)

// 업적 네온사인. 배지마다 색이 다르고, 강조 색을 바꿔도 그대로다.
internal val BadgeMint = NeonMint
internal val BadgeYellow = Color(0xFFFFE66D)
internal val BadgeOrange = Color(0xFFFF7A3D)
internal val BadgeViolet = Color(0xFFA07BFF)
internal val BadgePink = Color(0xFFFF6BC1)
internal val BadgeCyan = Color(0xFF36D6FF)
internal val BadgeGold = Color(0xFFFFC23D)
internal val BadgeLime = Color(0xFFC6FF3D)
internal val BadgeCoral = Color(0xFFFF5C7A)

/** 설정에서 고른 강조 색의 값. */
val AccentColor.color: Color
    get() = when (this) {
        AccentColor.MINT -> NeonMint
        AccentColor.VIOLET -> Color(0xFFA584FF)
        AccentColor.CYAN -> Color(0xFF36D6FF)
        AccentColor.LIME -> Color(0xFFC6FF3D)
        AccentColor.CORAL -> Color(0xFFFF6B8F)
        AccentColor.AMBER -> Color(0xFFFFB938)
    }

private val GrassEmpty = Color(0xFF23282E)

private const val SOFT_ALPHA = 0.16f

/** 아이콘 배경, 휴식 배너, 선택 칩에 쓰는 옅은 강조 색. */
fun softOf(accent: Color): Color = accent.copy(alpha = SOFT_ALPHA).compositeOver(Surface)

/** 연습 잔디 5단계 (0분, 1–14, 15–29, 30–59, 60분 이상). */
fun grassColors(accent: Color): List<Color> =
    listOf(GrassEmpty) + listOf(0.25f, 0.45f, 0.7f, 1f).map { accent.copy(alpha = it).compositeOver(Surface) }

/** 사용자가 악기에 고르는 색. 첫 두 개가 기본 팔레트다. */
val InstrumentColors = listOf(
    NeonMint,
    Sand,
    Color(0xFFFF9A5C),
    Color(0xFF5CA8FF),
    Color(0xFFC08BFF),
    Color(0xFFFF7FA0)
)

// 밝은 테마 때 저장한 색. 어두운 바탕에서 읽히게 같은 순서의 새 색으로 보여 준다.
private val oldInstrumentColors =
    listOf(0xFF1F7F6D, 0xFFB5803A, 0xFFC0662F, 0xFF3F6FA8, 0xFF8A5A9E, 0xFFB8506B).map { Color(it).toArgb() }

/** 저장된 악기 색을 화면에 그릴 색으로 바꾼다. 저장 값은 그대로 둔다. */
fun instrumentColor(stored: Int): Color {
    val index = oldInstrumentColors.indexOf(stored)
    return if (index >= 0) InstrumentColors[index] else Color(stored)
}
