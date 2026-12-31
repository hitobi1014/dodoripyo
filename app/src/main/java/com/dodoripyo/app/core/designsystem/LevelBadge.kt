package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.progress.LevelCalculator
import com.dodoripyo.app.domain.progress.LevelIcon

/** 캐릭터의 표정. */
enum class LevelMood { CALM, SLEEPY, HAPPY }

internal const val LEVEL_VIEW_WIDTH = 120f
internal const val LEVEL_VIEW_HEIGHT = 140f
private const val EYE_RADIUS = 4f
private const val EYE_STROKE = 2.8f
private const val MOUTH_STROKE = 2.4f

/** 악기 캐릭터와 머리 위에 쌓인 음표. [icon]은 그 레벨의 악기가 기본이다. 레벨은 옆의 글자가 알리므로 낭독기에는 숨긴다. */
@Composable
fun LevelBadge(
    level: Int,
    modifier: Modifier = Modifier,
    mood: LevelMood = LevelMood.CALM,
    icon: LevelIcon = LevelCalculator.icon(level)
) {
    val art = levelArt(icon)
    Box(
        modifier = modifier
            .background(LevelTile, RoundedCornerShape(DodoRadius.card))
            .padding(DodoSpacing.tiny)
            .aspectRatio(LEVEL_VIEW_WIDTH / LEVEL_VIEW_HEIGHT)
    ) {
        Character(art, mood)
        Layer(noteRes(LevelCalculator.noteCount(level)))
        when (mood) {
            LevelMood.CALM -> Unit
            LevelMood.SLEEPY -> Layer(R.drawable.ic_level_sleep)
            LevelMood.HAPPY -> Layer(R.drawable.ic_level_sparkle)
        }
    }
}

/**
 * 음표 없이 악기만 담은 정사각형 칸. 아직 만나지 못한 악기([isMet]이 false)는 색과 얼굴 없이 그림자만 보인다.
 * 이름은 옆의 글자가 알리므로 낭독기에는 숨긴다.
 */
@Composable
fun LevelPortrait(icon: LevelIcon, isMet: Boolean, modifier: Modifier = Modifier) {
    val art = levelArt(icon)
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(DodoRadius.card)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(if (isMet) LevelTile else colors.surface, shape)
            .padding(DodoSpacing.tiny),
        contentAlignment = Alignment.BottomCenter
    ) {
        // 그림 위쪽은 음표 자리라 비어 있다. 아래를 맞추고 넘치는 위쪽을 자른다.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(Alignment.Bottom, unbounded = true)
                .aspectRatio(LEVEL_VIEW_WIDTH / LEVEL_VIEW_HEIGHT)
        ) {
            if (isMet) Character(art, LevelMood.CALM) else Layer(art.body, ColorFilter.tint(colors.outline))
        }
    }
}

/** 칭호로 쓰는 악기 이름. */
@Composable
fun levelIconName(level: Int): String = levelIconName(LevelCalculator.icon(level))

@Composable
fun levelIconName(icon: LevelIcon): String = stringResource(levelArt(icon).name)

/** 악기의 한 줄 소개. */
@Composable
fun levelIconIntro(icon: LevelIcon): String = stringResource(levelArt(icon).intro)

/** 그 악기만의 말. */
@Composable
fun levelIconLines(icon: LevelIcon): List<String> = stringArrayResource(levelArt(icon).lines).toList()

@Composable
private fun Character(art: LevelArt, mood: LevelMood) {
    Layer(art.body)
    art.face?.let { face -> Canvas(Modifier.fillMaxSize()) { drawFace(face, mood) } }
}

@Composable
private fun Layer(id: Int, colorFilter: ColorFilter? = null) {
    Image(
        painter = painterResource(id),
        contentDescription = null,
        modifier = Modifier.fillMaxSize(),
        colorFilter = colorFilter
    )
}

private fun noteRes(count: Int): Int = when (count) {
    1 -> R.drawable.ic_level_notes_1
    2 -> R.drawable.ic_level_notes_2
    else -> R.drawable.ic_level_notes_3
}

// 얼굴 가운데를 원점으로 두고 뷰포트 단위로 그린다.
internal fun DrawScope.drawFace(face: LevelFace, mood: LevelMood) {
    val unit = size.width / LEVEL_VIEW_WIDTH
    withTransform({
        scale(unit, unit, Offset.Zero)
        translate(face.x, face.y)
        scale(face.scale, face.scale, Offset.Zero)
    }) {
        val ink = if (face.isLight) Color.White else LevelInk
        listOf(-face.gap, face.gap).forEach { x ->
            drawEye(x, ink, mood, hasShine = !face.isLight)
            if (face.hasCheeks) drawCheek(if (x < 0) x - 7f else x + 7f)
        }
        val isOpen = mood == LevelMood.HAPPY || (mood == LevelMood.CALM && face.isOpen)
        if (isOpen) drawOpenMouth(ink) else drawSmile(ink)
    }
}

private fun DrawScope.drawEye(x: Float, ink: Color, mood: LevelMood, hasShine: Boolean) {
    if (mood == LevelMood.CALM) {
        drawCircle(ink, EYE_RADIUS, Offset(x, 0f))
        if (hasShine) drawCircle(Color.White, 1.4f, Offset(x + 1.4f, -1.5f))
        return
    }
    // 졸리면 아래로, 신나면 위로 휜 눈.
    val (edge, bend) = if (mood == LevelMood.SLEEPY) -1f to 4f else 2f to -5f
    drawPath(curve(x, edge, bend), ink, style = roundStroke(EYE_STROKE))
}

private fun DrawScope.drawSmile(ink: Color) = drawPath(curve(0f, 5f, 11f), ink, style = roundStroke(EYE_STROKE))

private fun DrawScope.drawOpenMouth(ink: Color) {
    val mouth = Path().apply {
        moveTo(-6f, 5f)
        quadraticTo(0f, 7f, 6f, 5f)
        quadraticTo(5f, 14f, 0f, 14f)
        quadraticTo(-5f, 14f, -6f, 5f)
        close()
    }
    drawPath(mouth, LevelMouth)
    drawPath(mouth, ink, style = roundStroke(MOUTH_STROKE))
}

private fun DrawScope.drawCheek(x: Float) = drawOval(LevelCheek, Offset(x - 5f, 4.8f), Size(10f, 6.4f))

private fun curve(x: Float, edge: Float, bend: Float) = Path().apply {
    moveTo(x - 5f, edge)
    quadraticTo(x, bend, x + 5f, edge)
}

private fun roundStroke(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
