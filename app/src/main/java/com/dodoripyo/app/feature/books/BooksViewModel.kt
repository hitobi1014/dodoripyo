package com.dodoripyo.app.feature.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.BookRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@HiltViewModel
class BooksViewModel @Inject constructor(repository: BookRepository) : ViewModel() {
    private val isShowingArchived = MutableStateFlow(false)

    val uiState: StateFlow<BooksUiState> = combine(
        repository.observeBooks(),
        repository.observeArchivedBooks(),
        isShowingArchived
    ) { active, archived, showArchived ->
        BooksUiState(false, if (showArchived) archived else active, showArchived)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), BooksUiState())

    fun onShowArchivedToggle() = isShowingArchived.update { !it }
}
