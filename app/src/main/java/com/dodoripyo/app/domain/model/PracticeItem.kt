package com.dodoripyo.app.domain.model

enum class ItemType { REPS, TIME }

/** 연습 항목. [targets]는 세트별 목표이며 횟수형은 회수, 시간형은 초다. */
data class PracticeItem(
    val id: String,
    val categoryId: String,
    val name: String,
    val type: ItemType,
    val targets: List<Int>,
    /** 곡에서 자동으로 생긴 항목이면 그 곡의 id. 이름 변경·보관은 곡에서 한다(Q27). */
    val songId: String? = null
)

data class ItemGroup(val category: ItemCategory, val items: List<PracticeItem>)
