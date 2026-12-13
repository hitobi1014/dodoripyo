package com.dodoripyo.app.domain.model

/** 끝낸 연습 한 건. */
data class PracticeRecord(
    val id: String,
    val instrumentId: String,
    val startedAt: Long,
    val activeSeconds: Int,
    val routineCompleted: Boolean,
    val memo: String?,
    /** 담았던 항목. 연습 순서다. */
    val items: List<PracticedItem>
)

data class PracticedItem(
    val name: String,
    val type: ItemType,
    val xpPerRep: Int,
    val activeSeconds: Int,
    val doneSetCount: Int,
    /** 완료한 세트의 실제 값 합. 횟수형은 회수, 시간형은 초다. */
    val completedReps: Int
) {
    /** 세트도 시간도 없이 지나간 항목은 연습한 것으로 치지 않는다. */
    val isPracticed: Boolean get() = doneSetCount > 0 || activeSeconds > 0
}
