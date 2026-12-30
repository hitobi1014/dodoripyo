package com.dodoripyo.app.feature.songs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.FavoriteButton
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.Song

@Composable
internal fun LibrarySegments(selected: LibrarySegment, onSelect: (LibrarySegment) -> Unit) {
    Surface(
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

@Composable
internal fun SongFilterBar(
    filter: SongFilter,
    instruments: List<Instrument>,
    onSortChange: (SongSort) -> Unit,
    onInstrumentChange: (String?) -> Unit,
    onShowArchivedToggle: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        SongSort.entries.forEach { sort ->
            val label = when (sort) {
                SongSort.RECENT -> R.string.songs_sort_recent
                SongSort.TITLE -> R.string.songs_sort_title
            }
            FilterChip(
                selected = filter.sort == sort,
                onClick = { onSortChange(sort) },
                label = { Text(stringResource(label)) }
            )
        }
        FilterChip(
            selected = filter.showArchived,
            onClick = onShowArchivedToggle,
            label = { Text(stringResource(R.string.songs_archived)) }
        )
        // 악기를 누르면 그 악기의 곡만, 다시 누르면 전체를 보여 준다.
        instruments.forEach { instrument ->
            val selected = filter.instrumentId == instrument.id
            FilterChip(
                selected = selected,
                onClick = { onInstrumentChange(if (selected) null else instrument.id) },
                label = { Text(instrument.name) }
            )
        }
    }
}

/** [onToggleFavorite]가 없으면 별을 그리지 않는다. */
@Composable
internal fun SongCard(song: Song, onClick: () -> Unit, onEdit: () -> Unit, onToggleFavorite: (() -> Unit)?) {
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
