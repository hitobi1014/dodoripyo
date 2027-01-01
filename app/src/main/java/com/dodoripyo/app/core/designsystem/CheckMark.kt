package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

private const val VIEW = 24f
private const val STROKE = 2f

// ic_check의 가운데 선. 짧은 획과 긴 획의 꺾이는 곳이 전체의 30% 지점이다.
private val Start = Offset(4.1f, 12.7f)
private val Corner = Offset(9f, 17.6f)
private val End = Offset(20.3f, 6.3f)
private const val CORNER_AT = 0.3f

/** ic_check와 같은 모양의 체크. [progress](0~1)만큼 획을 따라 그린다. */
@Composable
fun CheckMark(progress: () -> Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val drawn = progress().coerceIn(0f, 1f)
        if (drawn == 0f) return@Canvas
        val unit = size.minDimension / VIEW
        val path = Path().apply {
            moveTo(Start.x * unit, Start.y * unit)
            val first = lerp(Start, Corner, (drawn / CORNER_AT).coerceAtMost(1f))
            lineTo(first.x * unit, first.y * unit)
            if (drawn > CORNER_AT) {
                val second = lerp(Corner, End, (drawn - CORNER_AT) / (1f - CORNER_AT))
                lineTo(second.x * unit, second.y * unit)
            }
        }
        drawPath(path, color, style = Stroke(STROKE * unit))
    }
}
