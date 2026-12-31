package com.dodoripyo.app.feature.books

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.ArchiveHeading
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.HeadingButton
import com.dodoripyo.app.core.designsystem.ListHeading
import com.dodoripyo.app.core.designsystem.XpBar
import com.dodoripyo.app.core.designsystem.chapterText
import com.dodoripyo.app.domain.model.Book
import com.dodoripyo.app.domain.model.ChapterRef

/** 곡 탭의 "교재" 세그먼트. */
@Composable
fun BooksContent(onAddBook: () -> Unit, onOpenBook: (String) -> Unit, viewModel: BooksViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            // 마지막 카드가 추가 버튼에 가리지 않게 한다.
            contentPadding = PaddingValues(bottom = DodoSpacing.fabClearance)
        ) {
            item {
                if (uiState.isShowingArchived) {
                    ArchiveHeading(stringResource(R.string.books_archive_title), viewModel::onShowArchivedToggle)
                } else {
                    ListHeading(stringResource(R.string.books_all), uiState.books.size) {
                        HeadingButton(
                            stringResource(R.string.songs_archived),
                            viewModel::onShowArchivedToggle,
                            R.drawable.ic_archive
                        )
                    }
                }
            }
            if (!uiState.isLoading && uiState.books.isEmpty()) {
                item {
                    val message = if (uiState.isShowingArchived) R.string.books_empty_archived else R.string.books_empty
                    Text(
                        text = stringResource(message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(uiState.books, key = { it.id }) { book -> BookCard(book) { onOpenBook(book.id) } }
        }
        if (!uiState.isShowingArchived) {
            ExtendedFloatingActionButton(
                onClick = onAddBook,
                icon = { Icon(painterResource(R.drawable.ic_add), stringResource(R.string.books_add)) },
                text = { Text(stringResource(R.string.books_add)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = DodoSpacing.screen)
            )
        }
    }
}

@Composable
private fun BookCard(book: Book, onClick: () -> Unit) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            Text(text = book.title, style = MaterialTheme.typography.titleSmall)
            book.author?.let { Caption(it) }
            BookProgress(book)
            if (book.sections.isNotEmpty()) Caption(book.sections.joinToString(" · ") { it.name })
        }
    }
}

/** 달성률 막대와 지금 연습할 챕터. 챕터를 등록하지 않았으면 그렇다고만 알린다. */
@Composable
internal fun BookProgress(book: Book) {
    val percent = book.progressPercent
    if (percent == null) {
        Caption(stringResource(R.string.book_no_chapters))
        return
    }
    XpBar(fraction = book.doneCount.toFloat() / book.chapters.size)
    val progress = stringResource(R.string.book_progress, book.doneCount, book.chapters.size, percent)
    val current = book.currentChapter
    val next = when {
        current == null -> stringResource(R.string.book_all_done)

        // 섹션마다 지금 번호가 따로 있어 하나만 보여 주면 헷갈린다.
        book.sections.isNotEmpty() -> stringResource(R.string.book_section_total, book.sections.size)

        else -> stringResource(R.string.book_current, chapterText(ChapterRef(current.number, current.name)))
    }
    Caption("$progress · $next")
}
