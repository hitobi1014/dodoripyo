package com.dodoripyo.app.core.designsystem

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import com.dodoripyo.app.domain.progress.LevelCalculator
import com.dodoripyo.app.domain.progress.LevelIcon

/** 알림처럼 Compose로 그릴 수 없는 곳에 쓰는 캐릭터 그림. [LevelPortrait]와 같은 구도다. */
fun levelBitmap(context: Context, icon: LevelIcon, size: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(LevelTile.toArgb())
    val canvas = Canvas(bitmap)
    // 그림 위쪽은 음표 자리라 비어 있다. 아래를 맞추고 넘치는 위쪽을 자른다.
    canvas.translate(0f, size - heightOf(size))
    canvas.drawCharacter(context, levelArt(icon), LevelMood.CALM, size)
    return bitmap
}

/** 음표와 표정까지 담은 그림. [LevelBadge]와 같고, 모서리가 둥근 밝은 칸을 함께 그린다. */
fun levelBadgeBitmap(context: Context, icon: LevelIcon, level: Int, mood: LevelMood, width: Int): Bitmap {
    val density = context.resources.displayMetrics.density
    val padding = (DodoSpacing.tiny.value * density).toInt()
    val radius = DodoRadius.card.value * density
    val inner = width - padding * 2
    val height = heightOf(inner).toInt() + padding * 2
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val tile = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LevelTile.toArgb() }
    canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, tile)
    canvas.translate(padding.toFloat(), padding.toFloat())
    canvas.drawCharacter(context, levelArt(icon), mood, inner)
    canvas.drawLayer(context, noteRes(LevelCalculator.noteCount(level)), inner)
    moodRes(mood)?.let { canvas.drawLayer(context, it, inner) }
    return bitmap
}

fun levelIconName(context: Context, icon: LevelIcon): String = context.getString(levelArt(icon).name)

private fun heightOf(width: Int): Float = width * LEVEL_VIEW_HEIGHT / LEVEL_VIEW_WIDTH

private fun Canvas.drawCharacter(context: Context, art: LevelArt, mood: LevelMood, width: Int) {
    drawLayer(context, art.body, width)
    val face = art.face ?: return
    val size = Size(width.toFloat(), heightOf(width))
    CanvasDrawScope().draw(Density(context), LayoutDirection.Ltr, ComposeCanvas(this), size) { drawFace(face, mood) }
}

private fun Canvas.drawLayer(context: Context, id: Int, width: Int) {
    ContextCompat.getDrawable(context, id)?.apply {
        setBounds(0, 0, width, heightOf(width).toInt())
        draw(this@drawLayer)
    }
}
