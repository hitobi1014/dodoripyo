package com.dodoripyo.app.feature.feedback

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.domain.model.FeedbackPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val THUMBNAIL_SAMPLE = 8

/** 사진 한 장을 고르고, 크게 보고, 바꾸거나 뺀다. */
@Composable
internal fun PhotoSection(
    photo: FeedbackPhoto?,
    isReading: Boolean,
    isEnabled: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit
) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        if (photo == null || isReading) {
            DodoSettingRow(
                label = stringResource(R.string.feedback_photo_add),
                modifier = Modifier.clickable(enabled = isEnabled, onClick = onPick)
            ) {
                if (isReading) {
                    CircularProgressIndicator(modifier = Modifier.size(DodoSpacing.card))
                } else {
                    Icon(
                        painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            AttachedPhoto(photo, isEnabled, onPick, onRemove)
        }
    }
}

@Composable
private fun AttachedPhoto(photo: FeedbackPhoto, isEnabled: Boolean, onPick: () -> Unit, onRemove: () -> Unit) {
    var isOpened by remember { mutableStateOf(false) }
    if (isOpened) PhotoDialog(photo) { isOpened = false }
    val thumbnail by decodedPhoto(photo, THUMBNAIL_SAMPLE)
    Row(
        modifier = Modifier.padding(DodoSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        thumbnail?.let {
            Image(
                bitmap = it,
                contentDescription = stringResource(R.string.feedback_photo_view),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 64.dp, height = 88.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { isOpened = true }
            )
        }
        Column {
            Text(
                text = stringResource(R.string.feedback_photo_attached),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = DodoSpacing.medium)
            )
            Row {
                TextButton(onClick = onPick, enabled = isEnabled) {
                    Text(stringResource(R.string.feedback_photo_change))
                }
                TextButton(onClick = onRemove, enabled = isEnabled) {
                    Text(stringResource(R.string.feedback_photo_remove))
                }
            }
        }
    }
}

@Composable
private fun PhotoDialog(photo: FeedbackPhoto, onDismiss: () -> Unit) {
    val image by decodedPhoto(photo, sampleSize = 1)
    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.feedback_photo_attached),
        confirm = DodoDialogAction(stringResource(R.string.settings_close), onDismiss)
    ) {
        image?.let {
            Image(
                bitmap = it,
                contentDescription = stringResource(R.string.feedback_photo_attached),
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun decodedPhoto(photo: FeedbackPhoto, sampleSize: Int): State<ImageBitmap?> =
    produceState<ImageBitmap?>(null, photo, sampleSize) {
        value = withContext(Dispatchers.Default) {
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeByteArray(photo.jpeg, 0, photo.jpeg.size, options)?.asImageBitmap()
        }
    }
