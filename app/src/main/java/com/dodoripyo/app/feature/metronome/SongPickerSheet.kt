package com.dodoripyo.app.feature.metronome

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.SongSectionTitle
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.songSections

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SongPickerSheet(uiState: MetronomeUiState, onSelect: (Song?) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Text(
            text = stringResource(R.string.metronome_load_song),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = DodoSpacing.screen, vertical = DodoSpacing.small)
        )
        LazyColumn {
            if (uiState.songs.isEmpty()) {
                item { PickerRow(stringResource(R.string.metronome_no_songs)) }
            }
            if (uiState.selectedSong != null) {
                item { PickerRow(stringResource(R.string.metronome_no_selection)) { onSelect(null) } }
            }
            val sections = songSections(uiState.songs)
            val hasFavorites = sections.any { it.isFavorite }
            sections.forEach { section ->
                if (hasFavorites) {
                    item(key = "s-${section.isFavorite}") {
                        SongSectionTitle(
                            section.isFavorite,
                            Modifier.padding(horizontal = DodoSpacing.screen, vertical = DodoSpacing.small)
                        )
                    }
                }
                items(section.songs, key = { it.id }) { song ->
                    val signature = stringResource(R.string.metronome_signature, song.beatsPerBar, song.beatUnit)
                    val bpm = stringResource(R.string.metronome_bpm_value, song.bpm)
                    val sections = song.sections.size.takeIf { it > 0 }
                        ?.let { stringResource(R.string.section_count, it) }
                    val detail = listOfNotNull(song.composer, signature, bpm, sections).joinToString(" · ")
                    PickerRow(song.title, detail) { onSelect(song) }
                }
            }
        }
    }
}

@Composable
private fun PickerRow(title: String, detail: String? = null, onClick: (() -> Unit)? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .heightIn(min = 56.dp)
            .padding(horizontal = DodoSpacing.screen, vertical = DodoSpacing.medium)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
