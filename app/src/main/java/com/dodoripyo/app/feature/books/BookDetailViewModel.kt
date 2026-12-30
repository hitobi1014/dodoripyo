package com.dodoripyo.app.feature.books

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.BookRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class BookDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BookRepository
) : ViewModel() {
    // 라우트 인자 이름과 같다.
    private val bookId: String = checkNotNull(savedStateHandle["bookId"])

    val uiState: StateFlow<BookDetailUiState> = repository.observeBook(bookId)
        .map { BookDetailUiState(isLoading = false, book = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), BookDetailUiState())

    fun onChapterDone(chapterId: String, isDone: Boolean) {
        viewModelScope.launch { repository.setChapterDone(chapterId, isDone) }
    }

    fun onChapterRename(chapterId: String, name: String) {
        viewModelScope.launch { repository.renameChapter(chapterId, name) }
    }
}
