package com.dodoripyo.app.feature.songs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.MultiPickerOption
import com.dodoripyo.app.core.designsystem.MultiPickerSheet
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.SongFolder

private val FolderMaxWidth = 200.dp

/** 곡 목록 위에 가로로 늘어놓는 폴더. [onCreate]가 없으면 만들기 칸을 그리지 않는다. */
@Composable
internal fun SongFolderRow(folders: List<SongFolder>, onOpen: (String) -> Unit, onCreate: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        folders.forEach { folder ->
            DodoCard(modifier = Modifier.widthIn(max = FolderMaxWidth).fillMaxHeight()) {
                Column(
                    modifier = Modifier
                        .clickable { onOpen(folder.id) }
                        .heightIn(min = DodoSpacing.xLarge)
                        .padding(horizontal = DodoSpacing.card, vertical = DodoSpacing.medium)
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Caption(stringResource(R.string.song_folder_count, folder.songs.size))
                }
            }
        }
        if (onCreate != null) {
            DodoCard(modifier = Modifier.fillMaxHeight()) {
                Row(
                    modifier = Modifier
                        .clickable(onClick = onCreate)
                        .fillMaxHeight()
                        .heightIn(min = DodoSpacing.xLarge)
                        .padding(horizontal = DodoSpacing.card),
                    horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.song_folder_create),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

/** 폴더 이름과 메모를 적는 창. 이름이 있어야 저장할 수 있다. */
@Composable
internal fun SongFolderDialog(
    title: String,
    initialName: String,
    initialMemo: String,
    onSave: (name: String, memo: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var memo by rememberSaveable { mutableStateOf(initialMemo) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
                DodoTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.song_folder_field_name)
                )
                DodoTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = stringResource(R.string.song_folder_field_memo),
                    singleLine = false
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, memo) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** 폴더에 담을 곡 여러 개를 고르는 시트. 제목과 작곡가로 검색한다. */
@Composable
internal fun SongMultiPickerSheet(songs: List<Song>, onConfirm: (List<String>) -> Unit, onDismiss: () -> Unit) {
    MultiPickerSheet(
        title = stringResource(R.string.song_folder_pick_title),
        hint = stringResource(R.string.song_folder_pick_hint),
        searchHint = stringResource(R.string.songs_search_hint),
        options = songs.map { song ->
            MultiPickerOption(
                id = song.id,
                title = song.title,
                detail = { songSummary(song) },
                searchTexts = listOfNotNull(song.title, song.composer)
            )
        },
        emptyText = stringResource(R.string.song_folder_pick_empty),
        confirmText = { count -> stringResource(R.string.picker_multi_add, count) },
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

/** 예: "파헬벨 · 4/4 · 지금 70 BPM". */
@Composable
internal fun songSummary(song: Song): String = listOfNotNull(
    song.composer,
    stringResource(R.string.songs_signature, song.beatsPerBar, song.beatUnit),
    stringResource(R.string.songs_bpm, song.bpm)
).joinToString(" · ")
