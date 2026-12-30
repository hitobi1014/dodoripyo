package com.dodoripyo.app.feature.songs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.REORDER_ROW_HEIGHT
import com.dodoripyo.app.core.designsystem.ReorderableColumn
import com.dodoripyo.app.domain.model.Song

/** 폴더 하나의 곡을 연주 순서대로 보여 준다. 곡을 누르면 메트로놈에 적용한다. */
@Composable
fun SongFolderScreen(
    onBack: () -> Unit,
    onOpenMetronome: () -> Unit,
    viewModel: SongFolderViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isPicking by rememberSaveable { mutableStateOf(false) }
    var isEditing by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SongFolderEffect.OpenMetronome -> onOpenMetronome()
                SongFolderEffect.Close -> onBack()
            }
        }
    }
    LaunchedEffect(uiState) {
        if (!uiState.isLoading && uiState.folder == null) onBack()
    }
    val folder = uiState.folder ?: return

    if (isPicking) {
        SongMultiPickerSheet(
            songs = uiState.pickerSongs,
            onConfirm = {
                viewModel.onAddSongs(it)
                isPicking = false
            },
            onDismiss = { isPicking = false }
        )
    }
    if (isEditing) {
        SongFolderDialog(
            title = stringResource(R.string.song_folder_edit),
            initialName = folder.name,
            initialMemo = folder.memo.orEmpty(),
            onSave = { name, memo ->
                viewModel.onEdit(name, memo)
                isEditing = false
            },
            onDismiss = { isEditing = false }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        FolderHeader(folder.name, onBack) { isEditing = true }
        folder.memo?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
        Caption(stringResource(R.string.song_folder_count, folder.songs.size))
        if (folder.songs.isEmpty()) {
            Text(stringResource(R.string.song_folder_empty), style = MaterialTheme.typography.bodyMedium)
        }
        ReorderableColumn(
            items = folder.songs,
            keyOf = { it.id },
            handleDescription = { stringResource(R.string.categories_reorder, it.title) },
            onReorder = viewModel::onReorder
        ) { song, modifier, handle ->
            FolderSongCard(
                song = song,
                modifier = modifier,
                handle = handle,
                onClick = { viewModel.onSongSelect(song) },
                onRemove = { viewModel.onRemoveSong(song.id) }
            )
        }
        DodoButton(
            onClick = { isPicking = true },
            modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
        ) {
            Text(stringResource(R.string.songs_add))
        }
        val isArchived = folder.archivedAt != null
        DodoOutlinedButton(
            onClick = if (isArchived) viewModel::onUnarchive else viewModel::onArchive,
            modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
        ) {
            Text(stringResource(if (isArchived) R.string.song_unarchive else R.string.song_folder_archive))
        }
        Caption(stringResource(R.string.song_folder_archive_hint))
    }
}

@Composable
private fun FolderHeader(name: String, onBack: () -> Unit, onEdit: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
        Text(text = name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = onEdit) {
            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.song_folder_edit))
        }
    }
}

@Composable
private fun FolderSongCard(
    song: Song,
    modifier: Modifier,
    handle: @Composable () -> Unit,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    DodoCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.clickable(onClick = onClick).height(REORDER_ROW_HEIGHT),
            verticalAlignment = Alignment.CenterVertically
        ) {
            handle()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = songSummary(song),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRemove) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.routine_remove_item, song.title))
            }
        }
    }
}
