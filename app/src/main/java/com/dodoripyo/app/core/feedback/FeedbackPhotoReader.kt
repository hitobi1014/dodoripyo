package com.dodoripyo.app.core.feedback

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.dodoripyo.app.domain.model.FeedbackPhoto
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 화면 캡처의 글자를 읽을 수 있는 크기. */
private const val MAX_SIDE = 2_400
private const val MAX_BYTES = 2 * 1024 * 1024
private val QUALITIES = listOf(85, 70, 50, 30)

/** 고른 사진을 서버가 받는 크기의 JPEG로 다시 만든다. 새로 만들면서 위치 같은 사진 정보는 빠진다. */
class FeedbackPhotoReader @Inject constructor(@param:ApplicationContext private val context: Context) {
    /** 읽을 수 없는 파일이면 null. */
    suspend fun read(uri: Uri): FeedbackPhoto? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.decode(uri)?.toJpeg()?.let(::FeedbackPhoto)
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }
}

private fun ContentResolver.decode(uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
    val source = openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null

    val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(source.width, source.height))
    val matrix = Matrix().apply {
        postScale(scale, scale)
        postRotate(rotation(uri))
    }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

/** 큰 사진을 통째로 메모리에 올리지 않게, [MAX_SIDE]보다 작아지지 않는 만큼만 줄여 읽는다. */
internal fun sampleSize(width: Int, height: Int): Int {
    var size = 1
    while (maxOf(width, height) / (size * 2) >= MAX_SIDE) size *= 2
    return size
}

/** 카메라 사진은 돌려 저장하지 않고 방향만 적어 둔다. */
private fun ContentResolver.rotation(uri: Uri): Float {
    val orientation = try {
        openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
    } catch (_: IOException) {
        null
    }
    return when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
}

private fun Bitmap.toJpeg(): ByteArray? = QUALITIES.firstNotNullOfOrNull { quality ->
    val output = ByteArrayOutputStream()
    if (!compress(Bitmap.CompressFormat.JPEG, quality, output)) return null
    output.toByteArray().takeIf { it.size <= MAX_BYTES }
}
