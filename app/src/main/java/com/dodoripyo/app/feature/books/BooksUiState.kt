package com.dodoripyo.app.feature.books

import com.dodoripyo.app.domain.model.Book

data class BooksUiState(
    val isLoading: Boolean = true,
    val books: List<Book> = emptyList(),
    val isShowingArchived: Boolean = false
)
