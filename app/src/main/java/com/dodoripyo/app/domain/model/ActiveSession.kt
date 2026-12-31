package com.dodoripyo.app.domain.model

data class SessionSet(
    val id: String,
    val target: Int,
    val actual: Int,
    val isDone: Boolean,
    /** 메트로놈을 켜고 끝낸 세트의 BPM(Q22). */
    val bpm: Int? = null,
    /** 타이머를 켠 채 다른 항목으로 가서 멈춘 세트의 남은 시간. */
    val timerRemainingMs: Long? = null,
    /** 교재 항목이면 이 세트로 연습하는 번호. */
    val chapterId: String? = null,
    val chapter: ChapterRef? = null
)

/** 세션에 담긴 항목. 목표와 휴식은 시작할 때 복사한 값이다. */
data class SessionEntry(
    val id: String,
    val itemId: String,
    val name: String,
    val type: ItemType,
    val restSeconds: Int,
    /** 지나간 차례에 쌓인 시간. 지금 차례의 시간은 [SessionClock]으로 더한다. */
    val activeSeconds: Int,
    val sets: List<SessionSet>,
    val categoryName: String = "",
    val isSongCategory: Boolean = false,
    /** 항목에 적어 둔 메모. */
    val itemMemo: String? = null,
    /** 이번 세션에서 적은 메모. */
    val memo: String? = null,
    /** 교재 항목이면 고를 수 있는 번호. */
    val bookChapters: List<BookChapter> = emptyList()
) {
    /** 이번에 연습하는 번호. 교재 항목이 아니거나 고르지 않았으면 비어 있다. */
    val chapters: List<ChapterRef> get() = sets.mapNotNull { it.chapter }.distinct()

    /** 번호마다의 세트. 교재 항목이 아니면 한 묶음이다. */
    val setsByChapter: List<List<SessionSet>> get() = sets.groupBy { it.chapterId }.values.toList()

    /** 루틴에 남길 세트 목표. 번호를 여러 개 골랐으면 첫 번호의 세트를 따른다. */
    val routineTargets: List<Int> get() = setsByChapter.firstOrNull().orEmpty().map { it.target }

    /** 그 번호 안에서 몇 번째 세트인지(1부터). */
    fun setNumber(setId: String): Int =
        setsByChapter.firstNotNullOfOrNull { group -> group.indexOfFirst { it.id == setId }.takeIf { it >= 0 } }
            ?.plus(1) ?: 0

    val isAllDone: Boolean get() = sets.isNotEmpty() && sets.all { it.isDone }
}

data class ActiveSession(
    val id: String,
    val instrumentId: String,
    val routineId: String?,
    val clock: SessionClock,
    val entries: List<SessionEntry>,
    val memo: String? = null
) {
    /** 화면에 보일 연습 시간. 항목을 고르기 전에는 시간이 가지 않고 0이다. */
    fun elapsedMs(now: Long): Long = if (entries.isEmpty()) 0 else clock.elapsedMs(now)

    /** 연습 시간이 가고 있는지. 쉬는 중은 포함하고, 일시정지했거나 항목을 고르기 전이면 아니다. */
    val isRunning: Boolean get() = entries.isNotEmpty() && clock.pausedAt == null

    /** 완료한 세트가 하나라도 있는지. 없으면 저장할 기록이 없다. */
    val hasDoneSet: Boolean get() = entries.any { entry -> entry.sets.any { it.isDone } }

    /** 하단 [세트 완료]가 끝낼 세트. 타이머가 도는 세트가 먼저고, 없으면 지금 항목의 안 끝낸 첫 세트다. */
    val setToComplete: SessionSet?
        get() {
            val pending = entries.getOrNull(clock.currentIndex)?.sets.orEmpty().filter { !it.isDone }
            return pending.firstOrNull { it.id == clock.setTimerSetId } ?: pending.firstOrNull()
        }
    val incompleteSetCount: Int get() = entries.sumOf { entry -> entry.sets.count { !it.isDone } }
}
