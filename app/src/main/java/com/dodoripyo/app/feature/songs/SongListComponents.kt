package com.dodoripyo.app.feature.songs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.CoachTarget
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSelectButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.FavoriteButton
import com.dodoripyo.app.core.designsystem.SelectOption
import com.dodoripyo.app.core.designsystem.coachTarget
import com.dodoripyo.app.core.designsystem.toOption
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.Song

@Composable
internal fun LibrarySegments(selected: LibrarySegment, onSelect: (LibrarySegment) -> Unit) {
    Surface(
        modifier = Modifier.coachTarget(CoachTarget.LIBRARY_SEGMENTS),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(DodoRadius.button)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(DodoSpacing.tiny)) {
            LibrarySegment.entries.forEach { segment ->
                val label = when (segment) {
                    LibrarySegment.SONGS -> R.string.segment_songs
                    LibrarySegment.BOOKS -> R.string.segment_books
                    LibrarySegment.ITEMS -> R.string.segment_items
                    LibrarySegment.ROUTINES -> R.string.segment_routines
                }
                Surface(
                    selected = segment == selected,
                    onClick = { onSelect(segment) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(DodoRadius.button),
                    color = if (segment == selected) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Box(modifier = Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(label),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (segment == selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

/** "모든 곡" 아래의 악기 고르기와 정렬. 악기와 정렬은 따로 고르고 함께 적용된다. */
@Composable
internal fun SongFilterBar(
    filter: SongFilter,
    instruments: List<Instrument>,
    onSortChange: (SongSort) -> Unit,
    onInstrumentChange: (String?) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().coachTarget(CoachTarget.LIBRARY_FILTER),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        val all = SelectOption<String?>(null, stringResource(R.string.songs_all_instruments))
        DodoSelectButton(
            title = stringResource(R.string.songs_filter_instrument),
            selected = filter.instrumentId,
            options = listOf(all) + instruments.map { it.toOption() },
            onSelect = onInstrumentChange,
            modifier = Modifier.weight(1f, fill = false),
            isActive = filter.instrumentId != null
        )
        DodoSelectButton(
            title = stringResource(R.string.songs_sort),
            selected = filter.sort,
            options = listOf(
                SelectOption(SongSort.RECENT, stringResource(R.string.songs_sort_recent)),
                SelectOption(SongSort.TITLE, stringResource(R.string.songs_sort_title))
            ),
            onSelect = onSortChange,
            icon = R.drawable.ic_sort
        )
    }
}

/** [folders]는 곡이 담긴 폴더 이름이다. [onToggleFavorite]가 없으면 별을 그리지 않는다. */
@Composable
internal fun SongCard(
    song: Song,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onToggleFavorite: (() -> Unit)?,
    folders: List<String> = emptyList()
) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.clickable(onClick = onClick).padding(DodoSpacing.card),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)) {
                Text(text = song.title, style = MaterialTheme.typography.titleSmall)
                val signature = stringResource(R.string.songs_signature, song.beatsPerBar, song.beatUnit)
                val muted = MaterialTheme.colorScheme.onSurfaceVariant
                Text(
                    text = listOfNotNull(song.composer, signature).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted
                )
                val target = song.targetBpm
                val bpm = if (target == null) {
                    stringResource(R.string.songs_bpm, song.bpm)
                } else {
                    stringResource(R.string.songs_bpm_to_target, song.bpm, target)
                }
                val sections = song.sections.size.takeIf { it > 0 }?.let { stringResource(R.string.section_count, it) }
                Text(
                    text = listOfNotNull(bpm, sections).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted
                )
                if (folders.isNotEmpty()) FolderNames(folders)
            }
            if (onToggleFavorite != null) {
                FavoriteButton(isFavorite = song.favorite, onClick = onToggleFavorite)
            }
            IconButton(onClick = onEdit) {
                Icon(
                    painterResource(R.drawable.ic_edit),
                    contentDescription = stringResource(R.string.songs_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** 곡이 담긴 폴더. 폴더와 곡 목록이 따로 노는 것이 아니라 이어져 있음을 보여 준다. */
@Composable
private fun FolderNames(names: List<String>) {
    val colors = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(R.drawable.ic_folder),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = names.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = colors.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
