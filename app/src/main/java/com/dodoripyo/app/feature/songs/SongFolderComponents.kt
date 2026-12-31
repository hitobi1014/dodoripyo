package com.dodoripyo.app.feature.songs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.MultiPickerOption
import com.dodoripyo.app.core.designsystem.MultiPickerSheet
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.SongFolder

private val FolderWidth = 152.dp

/** 가로로 늘어놓는 폴더. 폴더 모양 탭이 달린 칸이라 곡 카드와 구분된다. */
@Composable
internal fun SongFolderRow(folders: List<SongFolder>, onOpen: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
        items(folders, key = { it.id }) { folder -> FolderTile(folder) { onOpen(folder.id) } }
    }
}

@Composable
private fun FolderTile(folder: SongFolder, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.width(FolderWidth),
        shape = RoundedCornerShape(DodoRadius.card),
        color = colors.primaryContainer.copy(alpha = 0.35f),
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(DodoSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_folder), contentDescription = null, tint = colors.primary)
                Spacer(Modifier.weight(1f))
                Caption(stringResource(R.string.song_folder_count, folder.songs.size))
            }
            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** 폴더가 아직 없을 때 폴더가 무엇인지 알려 준다. */
@Composable
internal fun FolderHint(onCreate: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onCreate,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DodoRadius.card),
        color = Color.Transparent,
        contentColor = colors.onSurfaceVariant,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Row(
            modifier = Modifier.padding(DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_folder), contentDescription = null, tint = colors.primary)
            Text(stringResource(R.string.song_folder_hint), style = MaterialTheme.typography.bodySmall)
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
    DodoDialog(
        onDismiss = onDismiss,
        title = title,
        confirm = DodoDialogAction(
            text = stringResource(R.string.save),
            onClick = { onSave(name, memo) },
            enabled = name.isNotBlank()
        ),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss)
    ) {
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
