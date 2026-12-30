package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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

/** 캐릭터의 표정. */
enum class LevelMood { CALM, SLEEPY, HAPPY }

private const val VIEW_WIDTH = 120f
private const val VIEW_HEIGHT = 140f
private const val EYE_RADIUS = 4f
private const val EYE_STROKE = 2.8f
private const val MOUTH_STROKE = 2.4f

/** 그 레벨의 악기 캐릭터와 머리 위에 쌓인 음표. 레벨은 옆의 글자가 알리므로 낭독기에는 숨긴다. */
@Composable
fun LevelBadge(level: Int, modifier: Modifier = Modifier, mood: LevelMood = LevelMood.CALM) {
    val art = levelArt(LevelCalculator.icon(level))
    Box(
        modifier = modifier
            .background(LevelTile, RoundedCornerShape(DodoRadius.card))
            .padding(DodoSpacing.tiny)
            .aspectRatio(VIEW_WIDTH / VIEW_HEIGHT)
    ) {
        Layer(art.body)
        art.face?.let { face -> Canvas(Modifier.fillMaxSize()) { drawFace(face, mood) } }
        Layer(noteRes(LevelCalculator.noteCount(level)))
        when (mood) {
            LevelMood.CALM -> Unit
            LevelMood.SLEEPY -> Layer(R.drawable.ic_level_sleep)
            LevelMood.HAPPY -> Layer(R.drawable.ic_level_sparkle)
        }
    }
}

/** 칭호로 쓰는 악기 이름. */
@Composable
fun levelIconName(level: Int): String = stringResource(levelArt(LevelCalculator.icon(level)).name)

/** 그 악기만의 말. */
@Composable
fun levelIconLines(level: Int): List<String> =
    stringArrayResource(levelArt(LevelCalculator.icon(level)).lines).toList()

@Composable
private fun Layer(id: Int) {
    Image(painter = painterResource(id), contentDescription = null, modifier = Modifier.fillMaxSize())
}

private fun noteRes(count: Int): Int = when (count) {
    1 -> R.drawable.ic_level_notes_1
    2 -> R.drawable.ic_level_notes_2
    else -> R.drawable.ic_level_notes_3
}

// 얼굴 가운데를 원점으로 두고 뷰포트 단위로 그린다.
private fun DrawScope.drawFace(face: LevelFace, mood: LevelMood) {
    val unit = size.width / VIEW_WIDTH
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
