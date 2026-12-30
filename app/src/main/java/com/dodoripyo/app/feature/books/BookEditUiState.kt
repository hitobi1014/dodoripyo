package com.dodoripyo.app.feature.books

import com.dodoripyo.app.domain.model.Book
import com.dodoripyo.app.domain.model.Instrument

const val MAX_CHAPTERS = 500

/** 편집 중인 입력값. 제목만 필수이고, 챕터 수를 비우면 챕터가 없는 교재다. */
data class BookForm(
    val title: String = "",
    val author: String = "",
    val memo: String = "",
    val chapterCount: String = "",
    val instrumentId: String? = null
) {
    val isTitleValid: Boolean get() = title.isNotBlank()
    val isChapterCountValid: Boolean get() = chapterCount.isBlank() || chapterCount.toIntOrNull() in 0..MAX_CHAPTERS
    val isValid: Boolean get() = isTitleValid && isChapterCountValid

    /** 비어 있거나 잘못된 값은 0. */
    val chapters: Int get() = chapterCount.toIntOrNull()?.takeIf { it in 0..MAX_CHAPTERS } ?: 0

    /** [original]의 id와 보관 상태를 유지한 교재를 만든다. [isValid]일 때만 부른다. */
    fun toBook(original: Book): Book =
        original.copy(title = title, author = author, memo = memo, instrumentId = instrumentId)

    companion object {
        fun from(book: Book) = BookForm(
            title = book.title,
            author = book.author.orEmpty(),
            memo = book.memo.orEmpty(),
            chapterCount = if (book.chapters.isEmpty()) "" else book.chapters.size.toString(),
            instrumentId = book.instrumentId
        )
    }
}

data class BookEditUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val isArchived: Boolean = false,
    val form: BookForm = BookForm(),
    /** 저장돼 있는 챕터 수. 이보다 줄이면 안내한다. */
    val savedChapterCount: Int = 0,
    val instruments: List<Instrument> = emptyList(),
    /** 저장을 눌러 본 뒤에만 오류를 보여 준다. */
    val showErrors: Boolean = false
) {
    val isShrinking: Boolean get() = form.isChapterCountValid && form.chapters < savedChapterCount
}

sealed interface BookEditEffect {
    data object Close : BookEditEffect
}
