package com.dodoripyo.app.domain.model

import androidx.compose.foundation.layout.size

/** 교재(체르니 30 같은 책). [id]가 비어 있으면 아직 저장하지 않은 새 교재다. */
data class Book(
    val id: String = "",
    val title: String = "",
    val author: String? = null,
    val memo: String? = null,
    val instrumentId: String? = null,
    /** 번호 순서. 섹션으로 나눈 교재면 섹션 순서로 모두 이은 것이다. 챕터를 등록하지 않았으면 비어 있다. */
    val chapters: List<BookChapter> = emptyList(),
    val updatedAt: Long = 0,
    val archivedAt: Long? = null,
    /** 섹션(롱톤, 립슬러 등). 나누지 않은 교재면 비어 있다. */
    val sections: List<BookSection> = emptyList()
) {
    val doneCount: Int get() = chapters.count { it.isDone }

    /** 지금 연습할 챕터. 완료하지 않은 첫 챕터이고, 모두 끝냈거나 챕터가 없으면 null. */
    val currentChapter: BookChapter? get() = chapters.firstOrNull { !it.isDone }

    /** 달성률(%). 챕터가 없으면 null. 소수점은 버려서 모두 끝냈을 때만 100이다. */
    val progressPercent: Int? get() = if (chapters.isEmpty()) null else doneCount * 100 / chapters.size
}

/** 교재의 섹션. 섹션마다 연습 항목이 하나씩 있고, [chapters]의 번호는 1부터다. */
data class BookSection(val id: String, val name: String, val chapters: List<BookChapter> = emptyList()) {
    val doneCount: Int get() = chapters.count { it.isDone }
    val currentChapter: BookChapter? get() = chapters.firstOrNull { !it.isDone }
}

/** 저장할 섹션. [id]가 없으면 새 섹션이다. */
data class SectionDraft(val id: String? = null, val name: String, val chapterCount: Int)

data class BookChapter(val id: String, val number: Int, val name: String? = null, val doneAt: Long? = null) {
    val isDone: Boolean get() = doneAt != null
}

/** 연습 기록에 남은 챕터. [name]이 없으면 번호로 보여 준다. */
data class ChapterRef(val number: Int, val name: String?)

/** 교재로 쌓은 연습. [isPracticing]이면 지금 이 교재로 연습하는 중이다. */
data class BookUsage(val recordCount: Int, val isPracticing: Boolean)
