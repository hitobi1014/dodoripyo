package com.dodoripyo.app.domain.model

/** 연습 항목에 남긴 메모 하나. */
data class ItemNote(val id: String, val body: String, val createdAt: Long, val isPinned: Boolean = false)

/** 연습 중 화면에 보일 메모. 고정한 것이 먼저고, 없으면 가장 최근에 쓴 것이다. */
fun List<ItemNote>.shownNote(): ItemNote? = firstOrNull { it.isPinned } ?: maxByOrNull { it.createdAt }
