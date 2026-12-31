package com.dodoripyo.app.core.designsystem

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class SelectAllFieldTest {
    @Test
    fun `글자가 같으면 선택 영역을 그대로 둔다`() {
        val selected = TextFieldValue("1:30", TextRange(0, 4))
        assertEquals(selected, selected.following("1:30"))
    }

    @Test
    fun `친 글자가 고쳐지면 고친 글자를 따르고 커서를 끝에 둔다`() {
        val typed = TextFieldValue("130", TextRange(3))
        assertEquals(TextFieldValue("1:30", TextRange(4)), typed.following("1:30"))
    }
}
