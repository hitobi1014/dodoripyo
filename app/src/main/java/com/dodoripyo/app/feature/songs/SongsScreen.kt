package com.dodoripyo.app.feature.songs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.ArchiveHeading
import com.dodoripyo.app.core.designsystem.CoachTarget
import com.dodoripyo.app.core.designsystem.DodoSearchField
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.HeadingButton
import com.dodoripyo.app.core.designsystem.ListHeading
import com.dodoripyo.app.core.designsystem.ScrollToTopOnSearch
import com.dodoripyo.app.core.designsystem.SongSectionTitle
import com.dodoripyo.app.core.designsystem.coachTarget
import kotlinx.coroutines.Dispatchers

@Composable
fun SongsScreen(
    onAddSong: () -> Unit,
    onEditSong: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenMetronome: () -> Unit,
    // 다른 세그먼트의 내용. feature끼리 import하지 않으므로 내비게이션이 넣어 준다.
    booksContent: @Composable () -> Unit,
    itemsContent: @Composable (query: String) -> Unit,
    routinesContent: @Composable () -> Unit,
    viewModel: SongsViewModel = hiltViewModel()
) {
    // 입력값이 한 프레임 늦게 돌아오면 한글 조합이 깨지므로 즉시 수집한다.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    val filter = uiState.filter
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SongsEffect.OpenMetronome -> onOpenMetronome()
                is SongsEffect.OpenFolder -> onOpenFolder(effect.folderId)
            }
        }
    }
    var isCreatingFolder by rememberSaveable { mutableStateOf(false) }
    if (isCreatingFolder) {
        SongFolderDialog(
            title = stringResource(R.string.song_folder_create),
            initialName = "",
            initialMemo = "",
            onSave = { name, memo ->
                viewModel.onCreateFolder(name, memo)
                isCreatingFolder = false
            },
            onDismiss = { isCreatingFolder = false }
        )
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = DodoSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(
                text = stringResource(R.string.songs_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = DodoSpacing.screen)
            )
            LibrarySegments(selected = filter.segment, onSelect = viewModel::onSegmentChange)
            // 세그먼트를 옮겨도 입력칸과 키보드가 그대로 남도록 한 곳에서만 그린다.
            if (filter.segment.isSearchable) {
                val hint = if (filter.segment == LibrarySegment.ITEMS) {
                    R.string.items_search_hint
                } else {
                    R.string.songs_search_hint
                }
                DodoSearchField(
                    query = filter.query,
                    onQueryChange = viewModel::onQueryChange,
                    hint = stringResource(hint)
                )
            }

            if (filter.segment == LibrarySegment.BOOKS) booksContent()
            if (filter.segment == LibrarySegment.ITEMS) itemsContent(filter.query)
            if (filter.segment == LibrarySegment.ROUTINES) routinesContent()
            if (filter.segment != LibrarySegment.SONGS) return@Column

            // 폴더보다 곡 제목을 먼저 그리면 목록이 곡 제목에 맞춰져 폴더가 위로 숨는다.
            if (uiState.isLoading) return@Column
            val listState = rememberLazyListState()
            ScrollToTopOnSearch(listState, filter.query)
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
                // 마지막 카드가 추가 버튼에 가리지 않게 한다.
                contentPadding = PaddingValues(bottom = DodoSpacing.fabClearance)
            ) {
                val isArchive = filter.showArchived
                if (isArchive) {
                    item(key = "archive") {
                        ArchiveHeading(stringResource(R.string.songs_archive_title), viewModel::onShowArchivedToggle)
                    }
                }
                // 찾는 동안에는 결과가 바로 보이게 폴더를 접는다. 곡도 폴더도 없으면 곡 추가부터 안내한다.
                val hasContent = uiState.folders.isNotEmpty() || uiState.songCount > 0 || filter.instrumentId != null
                if (filter.query.isBlank() && hasContent && (!isArchive || uiState.folders.isNotEmpty())) {
                    item(key = "folders") {
                        FolderSection(uiState, onOpenFolder) { isCreatingFolder = true }
                    }
                }
                item(key = "songs") {
                    SongsHeading(uiState, viewModel)
                }
                if (uiState.sections.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(emptyMessage(filter)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // 즐겨찾기가 없으면 제목 없이 늘어놓는다.
                val hasFavorites = uiState.sections.any { it.isFavorite }
                uiState.sections.forEach { section ->
                    if (hasFavorites) {
                        item(key = "s-${section.isFavorite}") { SongSectionTitle(section.isFavorite) }
                    }
                    items(section.songs, key = { it.id }) { song ->
                        val isArchived = song.archivedAt != null
                        SongCard(
                            song = song,
                            // 보관한 곡은 눌러도 적용하지 않고 편집 화면(보관 취소)을 연다.
                            onClick = { if (isArchived) onEditSong(song.id) else viewModel.onSongSelect(song) },
                            onEdit = { onEditSong(song.id) },
                            onToggleFavorite = { viewModel.onToggleFavorite(song) }.takeUnless { isArchived },
                            folders = uiState.folderNames[song.id].orEmpty()
                        )
                    }
                }
            }
        }
        if (filter.segment == LibrarySegment.SONGS && !filter.showArchived) {
            ExtendedFloatingActionButton(
                onClick = onAddSong,
                // 확장 버튼은 글자의 접근성 정보를 지우므로 아이콘에 이름을 준다.
                icon = { Icon(painterResource(R.drawable.ic_add), stringResource(R.string.songs_add)) },
                text = { Text(stringResource(R.string.songs_add)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(DodoSpacing.screen)
                    .coachTarget(CoachTarget.LIBRARY_ADD)
            )
        }
    }
}

/** 폴더 묶음. 만들기 버튼은 폴더 제목 옆에 있어 곡 추가와 헷갈리지 않는다. */
@Composable
private fun FolderSection(uiState: SongsUiState, onOpen: (String) -> Unit, onCreate: () -> Unit) {
    Column(modifier = Modifier.coachTarget(CoachTarget.LIBRARY_FOLDERS)) {
        ListHeading(stringResource(R.string.songs_folders), uiState.folders.size.takeIf { it > 0 }) {
            if (!uiState.filter.showArchived) {
                HeadingButton(stringResource(R.string.song_folder_create), onCreate, R.drawable.ic_add)
            }
        }
        if (uiState.folders.isEmpty()) FolderHint(onCreate) else SongFolderRow(uiState.folders, onOpen)
    }
}

/** 곡 묶음의 제목과, 이 묶음에만 적용되는 악기 고르기와 정렬. */
@Composable
private fun SongsHeading(uiState: SongsUiState, viewModel: SongsViewModel) {
    val filter = uiState.filter
    val title = when {
        filter.query.isNotBlank() -> R.string.songs_results
        filter.showArchived -> R.string.segment_songs
        else -> R.string.songs_all
    }
    Column {
        ListHeading(stringResource(title), uiState.songCount) {
            if (!filter.showArchived) {
                HeadingButton(
                    stringResource(R.string.songs_archived),
                    viewModel::onShowArchivedToggle,
                    R.drawable.ic_archive
                )
            }
        }
        SongFilterBar(
            filter = filter,
            instruments = uiState.instruments,
            onSortChange = viewModel::onSortChange,
            onInstrumentChange = viewModel::onInstrumentFilterChange
        )
    }
}

private fun emptyMessage(filter: SongFilter): Int = when {
    filter.query.isNotBlank() || filter.instrumentId != null -> R.string.songs_empty_filtered
    filter.showArchived -> R.string.songs_empty_archived
    else -> R.string.songs_empty
}
