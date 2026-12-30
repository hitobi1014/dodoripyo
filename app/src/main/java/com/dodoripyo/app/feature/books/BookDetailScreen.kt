package com.dodoripyo.app.feature.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.chapterText
import com.dodoripyo.app.domain.model.Book
import com.dodoripyo.app.domain.model.BookChapter
import com.dodoripyo.app.domain.model.ChapterRef

/** 교재 하나의 달성률과 챕터 목록. 챕터를 누르면 완료를 켜고 끈다. */
@Composable
fun BookDetailScreen(onBack: () -> Unit, onEdit: (String) -> Unit, viewModel: BookDetailViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var renamingId by rememberSaveable { mutableStateOf<String?>(null) }
    val book = uiState.book
    LaunchedEffect(uiState) {
        if (!uiState.isLoading && uiState.book == null) onBack()
    }
    if (book == null) return

    book.chapters.firstOrNull { it.id == renamingId }?.let { chapter ->
        RenameDialog(
            chapter = chapter,
            onSave = {
                viewModel.onChapterRename(chapter.id, it)
                renamingId = null
            },
            onDismiss = { renamingId = null }
        )
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        item {
            DetailHeader(book.title, onBack) { onEdit(book.id) }
        }
        item { SummaryCard(book) { onEdit(book.id) } }
        items(book.chapters, key = { it.id }) { chapter ->
            ChapterRow(
                chapter = chapter,
                isCurrent = chapter.id == book.currentChapter?.id,
                onDoneChange = { viewModel.onChapterDone(chapter.id, it) },
                onRename = { renamingId = chapter.id }
            )
        }
    }
}

@Composable
private fun DetailHeader(title: String, onBack: () -> Unit, onEdit: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = DodoSpacing.small),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
        Text(text = title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = onEdit) {
            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.book_edit_title))
        }
    }
}

@Composable
private fun SummaryCard(book: Book, onAddChapters: () -> Unit) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            book.author?.let { Caption(it) }
            BookProgress(book)
            book.memo?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
            if (book.chapters.isEmpty()) {
                Caption(stringResource(R.string.book_no_chapters_hint))
                DodoOutlinedButton(onClick = onAddChapters, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.book_add_chapters))
                }
            }
        }
    }
}

@Composable
private fun ChapterRow(
    chapter: BookChapter,
    isCurrent: Boolean,
    onDoneChange: (Boolean) -> Unit,
    onRename: () -> Unit
) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .toggleable(value = chapter.isDone, role = Role.Checkbox, onValueChange = onDoneChange)
                    .padding(DodoSpacing.medium),
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 줄 전체가 눌리므로 체크 칸은 표시만 한다.
                Checkbox(checked = chapter.isDone, onCheckedChange = null)
                Column {
                    Text(
                        text = chapterText(ChapterRef(chapter.number, chapter.name)),
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (isCurrent) {
                        Text(
                            text = stringResource(R.string.book_current_badge),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            IconButton(onClick = onRename) {
                Icon(
                    painterResource(R.drawable.ic_edit),
                    contentDescription = stringResource(R.string.book_rename_chapter, chapter.number),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RenameDialog(chapter: BookChapter, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable(chapter.id) { mutableStateOf(chapter.name.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.book_rename_chapter, chapter.number)) },
        text = {
            DodoTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.book_field_chapter_name)
            )
        },
        confirmButton = { TextButton(onClick = { onSave(name) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
