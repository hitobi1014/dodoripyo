package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.util.lerp
import com.dodoripyo.app.domain.progress.AchievementType

/** 업적 아이콘 하나. 48×48 자리에 그린 네온관 두 가닥이다. */
private class NeonArt(val main: String, val accent: String, val mainColor: Color, val accentColor: Color)

private const val VIEW = 48f
private const val TUBE = 2.4f
private const val CORE = 0.9f

// 바깥에서 안쪽으로 겹쳐 번짐을 만든다. 굵기와 투명도.
private val GlowLayers = listOf(11f to 0.06f, 8f to 0.10f, 5.5f to 0.18f, 3.8f to 0.30f)

/** 네온사인으로 그린 업적. [isLit]이 아니면 불이 꺼진 유리관만 보인다. 이름은 옆의 글자가 알린다. */
@Composable
fun NeonBadge(type: AchievementType, isLit: Boolean, modifier: Modifier = Modifier) =
    NeonBadge(type, if (isLit) 1f else 0f, modifier)

/** 새로 얻은 업적. [progress]가 0에서 1로 가는 동안 네온사인을 켤 때처럼 두 번 깜빡인 뒤 켜진다. */
@Composable
fun NeonBadgeTurningOn(type: AchievementType, progress: () -> Float, modifier: Modifier = Modifier) =
    NeonBadge(type, flicker(progress()), modifier)

// 때와 밝기. 사이는 곧게 잇는다.
private val Flicker = listOf(0f to 0f, 0.2f to 0f, 0.3f to 0.9f, 0.4f to 0.1f, 0.55f to 0.8f, 0.65f to 0.2f, 1f to 1f)

private fun flicker(progress: Float): Float {
    val next = Flicker.indexOfFirst { it.first >= progress }.coerceAtLeast(1)
    val (from, dim) = Flicker[next - 1]
    val (to, bright) = Flicker[next]
    return lerp(dim, bright, ((progress - from) / (to - from)).coerceIn(0f, 1f))
}

@Composable
private fun NeonBadge(type: AchievementType, light: Float, modifier: Modifier) {
    val art = neonArt(type)
    val tubes = remember(type) { listOf(neonPath(art.main) to art.mainColor, neonPath(art.accent) to art.accentColor) }
    val glass = MaterialTheme.colorScheme.outline
    Canvas(modifier) {
        val unit = size.minDimension / VIEW
        scale(unit, unit, Offset.Zero) {
            // 불빛이 벽에 번진 자국.
            if (light > 0f) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(art.mainColor.copy(alpha = 0.22f * light), Color.Transparent),
                        center = Offset(VIEW / 2, VIEW / 2),
                        radius = VIEW / 2
                    ),
                    radius = VIEW / 2,
                    center = Offset(VIEW / 2, VIEW / 2)
                )
            }
            tubes.forEach { (path, color) -> drawTube(path, color, glass, light) }
        }
    }
}

private fun DrawScope.drawTube(path: Path, color: Color, glass: Color, light: Float) {
    if (light < 1f) drawPath(path, glass, style = tube(TUBE))
    if (light <= 0f) return
    GlowLayers.forEach { (width, alpha) -> drawPath(path, color, alpha * light, tube(width)) }
    drawPath(path, color, light, tube(TUBE))
    // 관 가운데는 하얗게 달아오른다.
    drawPath(path, Color.White, 0.75f * light, tube(CORE))
}

private fun tube(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun neonPath(data: String): Path = PathParser().parsePathString(data).toPath()

private fun neonArt(type: AchievementType): NeonArt = when (type) {
    AchievementType.FIRST_SESSION -> FirstNote
    AchievementType.STREAK_7 -> Flame
    AchievementType.STREAK_30 -> RepeatLoop
    AchievementType.TOTAL_10H -> Metronome
    AchievementType.TOTAL_100H -> GoldRecord
    AchievementType.SONG_TARGET_BPM -> TempoGauge
}

/** 처음 울린 음표와 퍼지는 빛. */
private val FirstNote = NeonArt(
    main = "M26,33 A5.5,4.5 0 1 1 15,33 A5.5,4.5 0 1 1 26,33 M26,33 V12 C27,18 35,18 34,26",
    accent = "M16,17 L12.5,13.5 M20,12 L18.5,7.5 M14,23.5 H9 M36,13 L39,9.5 M39,32 L42.5,34",
    mainColor = BadgeMint,
    accentColor = BadgeYellow
)

/** 이레 동안 꺼지지 않은 불꽃. */
private val Flame = NeonArt(
    main = "M25,5 C27,13 38,18 38,29.5 C38,37.5 32,43 24,43 C16,43 10,37.5 10,29.5 C10,23.5 14,20.5 15.5,15 " +
        "C18.5,17 20,19 20.5,22 C24,18 26,12 25,5 Z",
    accent = "M19.5,27 H28.5 L23,37.5",
    mainColor = BadgeOrange,
    accentColor = BadgeYellow
)

/** 한 달을 돌고 돈 도돌이표. */
private val RepeatLoop = NeonArt(
    main = "M7.5,18 A17.5,17.5 0 0 1 39.5,16 M40.5,8.5 V16.5 H32.5 " +
        "M40.5,30 A17.5,17.5 0 0 1 8.5,32 M7.5,39.5 V31.5 H15.5",
    accent = "M30,16.5 V31.5 M25,16.5 V31.5 M19,21 V21.1 M19,27 V27.1",
    mainColor = BadgeViolet,
    accentColor = BadgePink
)

/** 열 시간을 함께 센 메트로놈. */
private val Metronome = NeonArt(
    main = "M19,8 H29 L37,41 H11 Z M13.5,31 H34.5",
    accent = "M24,31 L36,10 M29.2,14.6 L35.2,18 M41,14 L44,11 M42.5,20 H46",
    mainColor = BadgeCyan,
    accentColor = BadgePink
)

/** 백 시간의 골드 레코드. */
private val GoldRecord = NeonArt(
    main = "M42,24 A18,18 0 1 1 6,24 A18,18 0 1 1 42,24 M31,24 A7,7 0 1 1 17,24 A7,7 0 1 1 31,24 M24,24 V24.1",
    accent = "M12,22 A12.2,12.2 0 0 1 22,12 M36,26 A12.2,12.2 0 0 1 26,36",
    mainColor = BadgeGold,
    accentColor = BadgeOrange
)

/** 목표 빠르기에 닿은 바늘. */
private val TempoGauge = NeonArt(
    main = "M10,37 A18,18 0 1 1 38,37 M13,25 H15.5 M16.2,17.2 L18,19 M24,14 V16.5",
    accent = "M24,27 L33.5,17.5 M27,17.5 H33.5 V24 M19,37 H29",
    mainColor = BadgeLime,
    accentColor = BadgeCoral
)
