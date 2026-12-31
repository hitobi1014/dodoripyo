package com.dodoripyo.app.feature.books

import androidx.compose.foundation.layout.size
import com.dodoripyo.app.domain.model.Book
import com.dodoripyo.app.domain.model.BookUsage
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.SectionDraft

const val MAX_CHAPTERS = 500

/** 편집 중인 입력값. 제목만 필수이고, 챕터 수를 비우면 챕터가 없는 교재다. */
data class BookForm(
    val title: String = "",
    val author: String = "",
    val memo: String = "",
    val chapterCount: String = "",
    val instrumentId: String? = null,
    /** 켜면 [chapterCount] 대신 [sections]를 저장한다. */
    val isSplit: Boolean = false,
    val sections: List<SectionForm> = emptyList()
) {
    val isTitleValid: Boolean get() = title.isNotBlank()
    val isChapterCountValid: Boolean get() = chapterCount.isBlank() || chapterCount.toIntOrNull() in 0..MAX_CHAPTERS
    val areSectionsValid: Boolean get() = !isSplit || sections.isNotEmpty()
    val isValid: Boolean get() = isTitleValid && (isSplit || isChapterCountValid) && areSectionsValid

    /** 저장할 섹션. 나누지 않으면 비어 있다. */
    val drafts: List<SectionDraft>
        get() = if (isSplit) sections.map { SectionDraft(it.id, it.name.trim(), it.count) } else emptyList()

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
            instrumentId = book.instrumentId,
            isSplit = book.sections.isNotEmpty(),
            sections = book.sections.map { SectionForm(it.id, it.id, it.name, it.chapters.size) }
        )
    }
}

/** 편집 중인 섹션. [key]는 목록에서 구분하는 값이고, [id]가 없으면 새 섹션이다. */
data class SectionForm(val key: String, val id: String?, val name: String, val count: Int)

data class BookEditUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val isArchived: Boolean = false,
    val form: BookForm = BookForm(),
    /** 저장돼 있는 제목. 고치다 만 제목 대신 삭제 확인 창에 보여 준다. */
    val savedTitle: String = "",
    /** 저장돼 있는 챕터 수. 이보다 줄이면 안내한다. */
    val savedChapterCount: Int = 0,
    /** 저장돼 있는 섹션. 없으면 나누지 않은 교재다. */
    val savedSectionIds: Set<String> = emptySet(),
    val instruments: List<Instrument> = emptyList(),
    /** 저장을 눌러 본 뒤에만 오류를 보여 준다. */
    val showErrors: Boolean = false,
    /** 삭제할지 묻는 중이면 이 교재로 쌓은 연습. */
    val deleting: BookUsage? = null
) {
    /** 나누지 않던 교재를 이번에 나눈다. 지금까지의 번호는 첫 섹션이 이어받는다. */
    val isFirstSplit: Boolean get() = !isNew && form.isSplit && savedSectionIds.isEmpty()

    /** 저장돼 있던 섹션을 뺐거나 나누기를 껐다. */
    val isRemovingSection: Boolean
        get() = !form.drafts.mapNotNull { it.id }.containsAll(savedSectionIds)

    val isShrinking: Boolean get() = !form.isSplit && savedSectionIds.isEmpty() && form.isChapterCountValid &&
        form.chapters < savedChapterCount
}

sealed interface BookEditEffect {
    data object Close : BookEditEffect
}
