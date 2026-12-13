package com.dodoripyo.app.domain.model

/** 연습 항목의 상위 분류. [isSong]인 '곡' 카테고리는 곡 라이브러리와 연결돼 있다(Q27). */
data class ItemCategory(val id: String, val name: String, val isSong: Boolean, val itemCount: Int)
