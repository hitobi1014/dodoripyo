package com.dodoripyo.app.domain.model

/** 앱 없이 연습한 것을 나중에 적은 기록. */
data class ManualEntry(
    val instrumentId: String,
    val startedAt: Long,
    val minutes: Int,
    val items: List<ManualItem>,
    val memo: String
)

data class ManualItem(val itemId: String, val type: ItemType, val sets: List<DoneSet>) {
    /** 따로 잰 시간이 없어 시간형 세트의 합만 항목 시간으로 본다. */
    val activeSeconds: Int get() = if (type == ItemType.TIME) sets.sumOf { it.actual } else 0
}
