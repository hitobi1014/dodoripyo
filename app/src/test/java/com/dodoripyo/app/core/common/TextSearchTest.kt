package com.dodoripyo.app.core.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextSearchTest {
    private fun assertFound(text: String, vararg queries: String) =
        queries.forEach { assertTrue("$it → $text", text.matchesSearch(it)) }

    private fun assertNotFound(text: String, vararg queries: String) =
        queries.forEach { assertFalse("$it → $text", text.matchesSearch(it)) }

    @Test
    fun `초성만, 글자와 섞어서, 중간부터 찾는다`() {
        assertFound("왕벌의 비행", "ㅇㅂㅇ", "ㅇㅂㅇㅂㅎ", "왕ㅂ", "ㅂㅎ", "ㅇ벌", "의ㅂ")
        assertNotFound("왕벌의 비행", "ㅇㅇ", "왕ㅎ", "ㅇㅂㅇㅂㅎㅎ")
    }

    @Test
    fun `띄어쓰기와 대소문자는 무시한다`() {
        assertFound("왕벌의 비행", "왕벌의비행", " 왕벌 의 ")
        assertFound("Czerny 30", "czerny", "Y3", "CZERNY 30")
        assertNotFound("Czerny 30", "czerny 31")
    }

    @Test
    fun `쌍자음은 구분한다`() {
        assertFound("꿈", "ㄲ", "꿈")
        assertNotFound("꿈", "ㄱ")
        assertNotFound("고향의 봄", "ㄲ")
    }

    @Test
    fun `키보드가 합친 겹받침 글자는 두 자음으로 푼다`() {
        assertFound("가을 소나타", "ㄱㅇㅅ")
        assertFound("고수", "ㄳ")
        assertFound("봄 소풍", "ㅄㅍ")
        assertFound("나의 하루 노래", "ㅎㄹㄴ")
        assertNotFound("고향", "ㄳ")
    }

    @Test
    fun `한글과 영문과 숫자가 섞인 제목도 찾는다`() {
        assertFound("체르니 30", "ㅊㄹㄴ30", "ㅊㄹㄴ 3", "니30")
        assertFound("Op.10 에튀드", "op.10ㅇㅌ")
    }

    @Test
    fun `첫 글자와 마지막 글자의 초성`() {
        assertFound("가", "ㄱ")
        assertFound("힣", "ㅎ")
    }

    @Test
    fun `빈 검색어는 모두와 맞고 빈 글은 검색어와 맞지 않는다`() {
        assertFound("왕벌의 비행", "", "  ")
        assertFound("", "")
        assertNotFound("", "ㄱ")
    }
}
