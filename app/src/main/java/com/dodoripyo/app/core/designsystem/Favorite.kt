package com.dodoripyo.app.core.designsystem

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R

/** 누르면 바로 켜지고 꺼지는 별. */
@Composable
fun FavoriteButton(isFavorite: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painterResource(if (isFavorite) R.drawable.ic_star else R.drawable.ic_star_outline),
            contentDescription = stringResource(
                if (isFavorite) R.string.routine_unfavorite else R.string.routine_favorite
            ),
            tint = MaterialTheme.colorScheme.primary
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
