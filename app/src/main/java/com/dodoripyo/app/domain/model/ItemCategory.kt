package com.dodoripyo.app.domain.model

/** 연습 항목의 상위 분류. [isSong]인 '곡'은 곡 라이브러리와(Q27), [isBook]인 '교재'는 교재 목록과 연결돼 있다. */
data class ItemCategory(
    val id: String,
    val name: String,
    val isSong: Boolean,
    val itemCount: Int,
    val isBook: Boolean = false
) {
    /** 항목이 자동으로 생기는 카테고리. 직접 항목을 넣거나 이름을 바꾸거나 보관할 수 없다. */
    val isLinked: Boolean get() = isSong || isBook
}
