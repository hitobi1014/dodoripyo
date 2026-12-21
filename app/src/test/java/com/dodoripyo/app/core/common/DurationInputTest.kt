package com.dodoripyo.app.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DurationInputTest {
    private fun input(typed: String, previous: String = "") = parseDurationInput(previous, typed)

    @Test
    fun `콜론 없이 넣으면 끝 두 자리가 초다`() {
        assertEquals(DurationInput("10:00", 600), input("1000"))
        assertEquals(DurationInput("1:20", 80), input("120"))
        assertEquals(DurationInput("65:00", 3900), input("6500"))
    }

    @Test
    fun `세 자리부터 바로 콜론이 붙는다`() {
        assertEquals(DurationInput("5:00", 300), input("500"))
    }

    @Test
    fun `두 자리까지는 콜론 없이 초로 읽는다`() {
        assertEquals(DurationInput("5", 5), input("5"))
        assertEquals(DurationInput("50", 50), input("50"))
    }

    @Test
    fun `콜론을 넣으면 그대로 따른다`() {
        assertEquals(DurationInput("1:10", 70), input("1:10"))
        assertEquals(DurationInput("1:", 60), input("1:"))
        assertEquals(DurationInput("1:1", 61), input("1:1"))
    }

    @Test
    fun `콜론 뒤에 숫자를 이어 치면 콜론 없이 다시 읽는다`() {
        assertEquals(DurationInput("50:00", 3000), input("5:000", previous = "5:00"))
        assertEquals(DurationInput("12:00", 720), input("1:200", previous = "1:20"))
    }

    @Test
    fun `지우면 콜론도 따라 줄어든다`() {
        assertEquals(DurationInput("5:0", 300), input("5:0"))
        assertEquals(DurationInput("5:", 300), input("5:"))
    }

    @Test
    fun `초가 60 이상이면 분으로 올린다`() {
        val result = input("190")
        assertEquals(150, result.seconds)
        assertEquals("2:30", result.seconds.toDurationText())
    }

    @Test
    fun `숫자와 콜론이 아닌 글자는 버린다`() {
        assertEquals(DurationInput("1:30", 90), input("1a:3b0"))
    }

    @Test
    fun `비우면 0초다`() {
        assertEquals(DurationInput("", 0), input(""))
        assertEquals(DurationInput("", 0), input("0"))
    }

    @Test
    fun `999분 59초까지 받는다`() {
        val result = input("99959")
        assertEquals(DurationInput("999:59", 59_999), result)
        assertFalse(result.isTooLarge)
    }

    @Test
    fun `999분을 넘기면 이전 값으로 되돌리고 막았다고 알린다`() {
        val digits = input("999590", previous = "999:59")
        assertTrue(digits.isTooLarge)
        assertEquals("999:59", digits.text)
        assertEquals(59_999, digits.seconds)

        assertTrue(input("1000:00", previous = "5:00").isTooLarge)
        assertEquals("5:00", input("1000:00", previous = "5:00").text)
        // 초를 올리면 1000분이 되는 경우
        assertTrue(input("99999", previous = "").isTooLarge)
    }

    @Test
    fun `아주 긴 숫자도 넘치지 않고 막는다`() {
        assertTrue(input("99999999999999", previous = "1:00").isTooLarge)
    }

    @Test
    fun `초를 글자로 바꾼다`() {
        assertEquals("1:30", 90.toDurationText())
        assertEquals("0:05", 5.toDurationText())
        assertEquals("65:00", 3900.toDurationText())
    }
}
