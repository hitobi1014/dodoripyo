package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.Rhythm

/** 기호 하나의 자리. [level]은 4분음표 박 기준 꼬리 수(4분 0, 8분 1, 16분 2). */
private data class Note(val x: Float, val level: Int, val isDotted: Boolean = false, val isRest: Boolean = false)

private fun notes(rhythm: Rhythm): List<Note> = when (rhythm) {
    Rhythm.QUARTER -> listOf(Note(20f, 0))
    Rhythm.EIGHTH -> listOf(Note(10f, 1), Note(30f, 1))
    Rhythm.TRIPLET -> listOf(Note(6f, 1), Note(20f, 1), Note(34f, 1))
    Rhythm.SIXTEENTH -> listOf(Note(5f, 2), Note(15f, 2), Note(25f, 2), Note(35f, 2))
    Rhythm.SHUFFLE -> listOf(Note(9f, 0), Note(31f, 1))
    Rhythm.DOTTED_EIGHTH -> listOf(Note(9f, 1, isDotted = true), Note(31f, 2))
    Rhythm.EIGHTH_SIXTEENTHS -> listOf(Note(7f, 1), Note(23f, 2), Note(34f, 2))
    Rhythm.SIXTEENTHS_EIGHTH -> listOf(Note(6f, 2), Note(17f, 2), Note(33f, 1))
    Rhythm.SYNCOPATION -> listOf(Note(6f, 2), Note(20f, 1), Note(34f, 2))
    Rhythm.OFFBEAT -> listOf(Note(10f, 1, isRest = true), Note(28f, 1))
}

private const val WIDTH = 46f
private const val HEIGHT = 36f
private const val HEAD_Y = 30f
private const val STEM_TOP = 10f
private const val STEM_OFFSET = 3.4f

/** 박 단위 음표([beatUnit])에 맞춘 리듬 기호. 8분음표 박자에서는 모든 음표의 꼬리가 하나 늘어난다. */
@Composable
fun RhythmGlyph(
    rhythm: Rhythm,
    beatUnit: Int,
    modifier: Modifier = Modifier,
    height: Dp = 32.dp,
    color: Color = LocalContentColor.current
) {
    val shift = when (beatUnit) {
        2 -> -1
        8 -> 1
        16 -> 2
        else -> 0
    }
    val notes = remember(rhythm) { notes(rhythm) }
    Canvas(modifier.size(width = height * (WIDTH / HEIGHT), height = height)) {
        scale(size.height / HEIGHT, pivot = Offset.Zero) {
            val stems = notes.filterNot { it.isRest }
            stems.forEach { drawHead(it, it.level + shift, color) }
            val isBeamed = stems.size > 1 && stems.all { it.level + shift >= 1 }
            if (isBeamed) drawBeams(stems, shift, color) else stems.forEach { drawFlags(it, it.level + shift, color) }
            notes.filter { it.isRest }.forEach { drawRest(it.x, it.level + shift, color) }
            if (rhythm.split == 3) drawTupletThree(color)
        }
    }
}

private fun DrawScope.drawHead(note: Note, flags: Int, color: Color) {
    rotate(-20f, pivot = Offset(note.x, HEAD_Y)) {
        drawOval(
            color = color,
            topLeft = Offset(note.x - 4.2f, HEAD_Y - 3.2f),
            size = Size(8.4f, 6.4f),
            // 2분음표는 속이 비어 있다.
            style = if (flags < 0) Stroke(1.6f) else Fill
        )
    }
    val stem = note.x + STEM_OFFSET
    drawLine(color, Offset(stem, HEAD_Y - 1f), Offset(stem, STEM_TOP), strokeWidth = 1.6f)
    if (note.isDotted) drawCircle(color, radius = 1.8f, center = Offset(note.x + 9f, HEAD_Y))
}

private fun DrawScope.drawBeams(notes: List<Note>, shift: Int, color: Color) {
    val levels = notes.map { it.level + shift }
    val top = levels.max()
    val gap = if (top > 2) 4.5f else 6f
    val thickness = if (top > 2) 2.6f else 3.2f
    for (beam in 1..top) {
        val y = STEM_TOP + 1f + (beam - 1) * gap
        notes.indices.forEach { i ->
            if (levels[i] < beam) return@forEach
            val x = notes[i].x + STEM_OFFSET
            val joinsNext = i + 1 < notes.size && levels[i + 1] >= beam
            val joinsPrevious = i > 0 && levels[i - 1] >= beam
            when {
                joinsNext -> drawLine(color, Offset(x, y), Offset(notes[i + 1].x + STEM_OFFSET, y), thickness)
                !joinsPrevious -> drawLine(color, Offset(x, y), Offset(x + if (i > 0) -6f else 6f, y), thickness)
            }
        }
    }
}

private fun DrawScope.drawFlags(note: Note, flags: Int, color: Color) {
    val x = note.x + STEM_OFFSET
    repeat(flags.coerceAtLeast(0)) { i ->
        val y = STEM_TOP + i * 4.5f
        val path = Path().apply {
            moveTo(x, y)
            cubicTo(x + 1f, y + 5f, x + 8f, y + 5f, x + 7f, y + 12f)
        }
        drawPath(path, color, style = Stroke(1.8f))
    }
}

private fun DrawScope.drawRest(x: Float, flags: Int, color: Color) {
    val path = Path()
    if (flags <= 0) {
        path.moveTo(x - 2f, 14f)
        path.lineTo(x + 3f, 20f)
        path.lineTo(x - 1f, 24f)
        path.lineTo(x + 3f, 29f)
    } else {
        path.moveTo(x + 4f, 18f)
        path.lineTo(x - 1f, 32f)
        repeat(flags) { i ->
            val y = 19f + i * 5f
            val tail = x + 4f - i * 1.8f
            path.moveTo(tail, y)
            path.quadraticTo(x, y + 4f, x - 3f, y)
            drawCircle(color, radius = 2f, center = Offset(x - 3f, y))
        }
    }
    drawPath(path, color, style = Stroke(2f))
}

/** 셋잇단 표시. 글꼴에 기대지 않고 선으로 그린다. */
private fun DrawScope.drawTupletThree(color: Color) {
    val path = Path().apply {
        moveTo(20.5f, 1f)
        cubicTo(26f, -0.5f, 26.5f, 4f, 22.5f, 4f)
        cubicTo(27f, 4f, 26f, 9f, 20.5f, 7f)
    }
    drawPath(path, color, style = Stroke(1.5f))
}

/** 박 단위 음표에 맞춘 리듬 이름. 8분음표 박자의 둘 나눔은 "16분"이 된다. */
@Composable
fun rhythmName(rhythm: Rhythm, beatUnit: Int): String {
    val half = beatUnit * 2
    val quarter = beatUnit * 4
    return when (rhythm) {
        Rhythm.QUARTER -> stringResource(R.string.rhythm_note, beatUnit)
        Rhythm.EIGHTH -> stringResource(R.string.rhythm_note, half)
        Rhythm.TRIPLET -> stringResource(R.string.rhythm_triplet)
        Rhythm.SIXTEENTH -> stringResource(R.string.rhythm_note, quarter)
        Rhythm.SHUFFLE -> stringResource(R.string.rhythm_shuffle)
        Rhythm.DOTTED_EIGHTH -> stringResource(R.string.rhythm_dotted, half, quarter)
        Rhythm.EIGHTH_SIXTEENTHS -> stringResource(R.string.rhythm_three_notes, half, quarter, quarter)
        Rhythm.SIXTEENTHS_EIGHTH -> stringResource(R.string.rhythm_three_notes, quarter, quarter, half)
        Rhythm.SYNCOPATION -> stringResource(R.string.rhythm_three_notes, quarter, half, quarter)
        Rhythm.OFFBEAT -> stringResource(R.string.rhythm_offbeat)
    }
}
