package com.dodoripyo.app.domain.model

/** 끝낸 연습 한 건의 요약. */
data class RecentSession(
    val startedAt: Long,
    val instrumentId: String,
    val activeSeconds: Int,
    /** 연습한 항목 이름. 연습 순서다. */
    val itemNames: List<String>
)
