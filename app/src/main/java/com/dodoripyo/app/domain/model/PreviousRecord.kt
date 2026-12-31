package com.dodoripyo.app.domain.model

/** 같은 항목을 지난번에 연습한 기록. [values]는 세트별 실제 회수, 시간형은 초다. */
data class PreviousRecord(val values: List<Int>, val bpm: Int?, val memo: String?, val numbers: List<Int> = emptyList())
