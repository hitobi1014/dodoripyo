package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val GLOW_ALPHA = 0.45f
private val GlowRadius = 10.dp

/** 약한 네온 번짐. XP 바, 주 버튼, 메트로놈의 현재 박처럼 핵심에만 쓴다. */
fun Modifier.neonGlow(color: Color, corner: Dp = DodoRadius.button): Modifier =
    dropShadow(RoundedCornerShape(corner), Shadow(radius = GlowRadius, color = color, alpha = GLOW_ALPHA))
