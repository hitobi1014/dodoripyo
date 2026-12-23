package com.dodoripyo.app.domain.model

/** 세션에서 항목을 연습한 하루의 기록. [values]는 끝낸 세트별 실제 회수이고 시간형은 초다. */
data class RecentRecord(val startedAt: Long, val values: List<Int>)
