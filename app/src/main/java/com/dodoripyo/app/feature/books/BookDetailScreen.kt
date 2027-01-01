package com.dodoripyo.app.feature.books

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoCheck
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.DodoMotion
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.XpBar
import com.dodoripyo.app.core.designsystem.chapterText
import com.dodoripyo.app.core.designsystem.foldMotion
import com.dodoripyo.app.core.designsystem.rememberToggleHaptic
import com.dodoripyo.app.domain.model.Book
import com.dodoripyo.app.domain.model.BookChapter
import com.dodoripyo.app.domain.model.BookSection
import com.dodoripyo.app.domain.model.ChapterRef

/** 교재 하나의 달성률과 챕터 목록. 챕터를 누르면 완료를 켜고 끈다. */
@Composable
fun BookDetailScreen(onBack: () -> Unit, onEdit: (String) -> Unit, viewModel: BookDetailViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var renamingId by rememberSaveable { mutableStateOf<String?>(null) }
    // 섹션이 많아도 한눈에 보이게 접어 두고 시작한다.
    var openSections by rememberSaveable { mutableStateOf(emptyList<String>()) }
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
        chapterRows(book.chapters.takeIf { book.sections.isEmpty() }.orEmpty(), book.currentChapter?.id, viewModel) {
            renamingId = it
        }
        book.sections.forEach { section ->
            val isOpen = section.id in openSections
            item(key = section.id) {
                // 접는 동안 사라지는 번호 위로 아래 섹션이 올라온다.
                Box(foldMotion().zIndex(1f)) {
                    SectionHeader(section, isOpen) {
                        openSections = if (isOpen) openSections - section.id else openSections + section.id
                    }
                }
            }
            if (isOpen) {
                chapterRows(section.chapters, section.currentChapter?.id, viewModel) { renamingId = it }
            }
        }
    }
}

private fun LazyListScope.chapterRows(
    chapters: List<BookChapter>,
    currentId: String?,
    viewModel: BookDetailViewModel,
    onRename: (String) -> Unit
) = items(chapters, key = { it.id }) { chapter ->
    ChapterRow(
        modifier = foldMotion(),
        chapter = chapter,
        isCurrent = chapter.id == currentId,
        onDoneChange = { viewModel.onChapterDone(chapter.id, it) },
        onRename = { onRename(chapter.id) }
    )
}

/** 섹션 하나의 이름과 달성률. 누르면 번호 목록을 펼치거나 접는다. */
@Composable
internal fun SectionHeader(section: BookSection, isOpen: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val state = stringResource(if (isOpen) R.string.items_expanded else R.string.items_collapsed)
    val turn by animateFloatAsState(if (isOpen) 180f else 0f, DodoMotion.expand(), label = "section")
    DodoCard(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { stateDescription = state }
                .padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = section.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.book_section_progress, section.doneCount, section.chapters.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Icon(
                    painterResource(R.drawable.ic_expand),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp).rotate(turn)
                )
            }
            if (section.chapters.isNotEmpty()) {
                XpBar(fraction = section.doneCount.toFloat() / section.chapters.size)
                val current = section.currentChapter
                Caption(
                    if (current == null) {
                        stringResource(R.string.book_all_done)
                    } else {
                        stringResource(R.string.book_current, chapterText(ChapterRef(current.number, current.name)))
                    }
                )
            }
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
    modifier: Modifier,
    chapter: BookChapter,
    isCurrent: Boolean,
    onDoneChange: (Boolean) -> Unit,
    onRename: () -> Unit
) {
    val onTap = rememberToggleHaptic(chapter.isDone)
    DodoCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .toggleable(value = chapter.isDone, role = Role.Checkbox) {
                        onTap()
                        onDoneChange(it)
                    }
                    .padding(DodoSpacing.medium),
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 줄 전체가 눌리므로 체크 칸은 표시만 한다.
                DodoCheck(chapter.isDone)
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
    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.book_rename_chapter, chapter.number),
        confirm = DodoDialogAction(stringResource(R.string.save), { onSave(name) }),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss)
    ) {
        DodoTextField(
            value = name,
            onValueChange = { name = it },
            label = stringResource(R.string.book_field_chapter_name)
        )
    }
}
