package com.dodoripyo.app.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R

private const val POP_SCALE = 1.35f

/** 누르면 바로 켜지고 꺼지는 하트 음표. 켜질 때 한 번 튀어 오른다. */
@Composable
fun FavoriteButton(isFavorite: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val scale = remember { Animatable(1f) }
    var wasFavorite by remember { mutableStateOf(isFavorite) }
    LaunchedEffect(isFavorite) {
        if (isFavorite && !wasFavorite) {
            scale.snapTo(POP_SCALE)
            scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
        }
        wasFavorite = isFavorite
    }
    IconButton(onClick = onClick) {
        Icon(
            painterResource(if (isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite),
            contentDescription = stringResource(
                if (isFavorite) R.string.routine_unfavorite else R.string.routine_favorite
            ),
            tint = if (isFavorite) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.size(28.dp).graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
        )
    }
}

/** 곡 목록에서 즐겨찾기 묶음과 나머지 묶음의 제목. */
@Composable
fun SongSectionTitle(isFavorite: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(if (isFavorite) R.string.routines_favorites else R.string.songs_others),
        style = MaterialTheme.typography.titleSmall,
        modifier = modifier
    )
}
