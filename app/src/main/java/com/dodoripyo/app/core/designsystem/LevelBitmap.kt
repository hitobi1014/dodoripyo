package com.dodoripyo.app.core.designsystem

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import com.dodoripyo.app.domain.progress.LevelIcon

/** 알림처럼 Compose로 그릴 수 없는 곳에 쓰는 캐릭터 그림. [LevelPortrait]와 같은 구도다. */
fun levelBitmap(context: Context, icon: LevelIcon, size: Int): Bitmap {
    val art = levelArt(icon)
    val height = size * LEVEL_VIEW_HEIGHT / LEVEL_VIEW_WIDTH
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(LevelTile.toArgb())
    val canvas = android.graphics.Canvas(bitmap)
    // 그림 위쪽은 음표 자리라 비어 있다. 아래를 맞추고 넘치는 위쪽을 자른다.
    canvas.translate(0f, size - height)
    ContextCompat.getDrawable(context, art.body)?.apply {
        setBounds(0, 0, size, height.toInt())
        draw(canvas)
    }
    art.face?.let { face ->
        CanvasDrawScope().draw(Density(context), LayoutDirection.Ltr, Canvas(canvas), Size(size.toFloat(), height)) {
            drawFace(face, LevelMood.CALM)
        }
    }
    return bitmap
}

fun levelIconName(context: Context, icon: LevelIcon): String = context.getString(levelArt(icon).name)
