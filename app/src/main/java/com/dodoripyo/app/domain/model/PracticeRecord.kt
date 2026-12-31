package com.dodoripyo.app.domain.model

import androidx.compose.foundation.layout.size

/** 끝낸 연습 한 건. */
data class PracticeRecord(
    val id: String,
    val instrumentId: String,
    val startedAt: Long,
    val activeSeconds: Int,
    val routineCompleted: Boolean,
    val memo: String?,
    val routineId: String? = null,
    val isManual: Boolean = false,
    /** 담았던 항목. 연습 순서다. */
    val items: List<PracticedItem>
)

/** 완료한 세트 하나. [actual]은 횟수형이면 회수, 시간형이면 초다. 교재 항목이면 [chapter]가 연습한 번호다. */
data class DoneSet(val actual: Int, val bpm: Int?, val chapter: ChapterRef? = null)

data class PracticedItem(
    val itemId: String,
    val name: String,
    val type: ItemType,
    val xpPerRep: Int,
    val activeSeconds: Int,
    val sets: List<DoneSet>,
    /** 이 연습에서 쓴 메모. 쓴 순서다. */
    val notes: List<String> = emptyList(),
    /** 교재 항목이면 담을 때의 번호. 끝낸 세트가 없을 때만 쓴다. */
    val chapter: ChapterRef? = null
) {
    /** 연습한 번호. */
    val chapters: List<ChapterRef>
        get() = sets.mapNotNull { it.chapter }.distinct().ifEmpty { listOfNotNull(chapter) }

    val doneSetCount: Int get() = sets.size

    /** 완료한 세트의 실제 값 합. 횟수형은 회수, 시간형은 초다. */
    val completedReps: Int get() = sets.sumOf { it.actual }

    /** 세트도 시간도 없이 지나간 항목은 연습한 것으로 치지 않는다. */
    val isPracticed: Boolean get() = doneSetCount > 0 || activeSeconds > 0
}
