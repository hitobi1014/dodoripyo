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
    val songId: String? = null,
    val restSeconds: Int = 60,
    val memo: String? = null,
    /** 횟수 1회의 무게. 악기 레벨 계산에 쓴다(Q26). */
    val xpPerRep: Int = 1,
    /** 교재에서 자동으로 생긴 항목이면 그 교재의 id. 이름 변경·보관은 교재에서 한다. */
    val bookId: String? = null,
    /** 섹션으로 나눈 교재의 항목이면 그 섹션의 id. */
    val sectionId: String? = null
)

data class ItemGroup(val category: ItemCategory, val items: List<PracticeItem>)
