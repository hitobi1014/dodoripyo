package com.dodoripyo.app.feature.books

import com.dodoripyo.app.domain.model.Book

/** 다 읽었는데 [book]이 없으면 지워진 교재다. */
data class BookDetailUiState(val isLoading: Boolean = true, val book: Book? = null)
