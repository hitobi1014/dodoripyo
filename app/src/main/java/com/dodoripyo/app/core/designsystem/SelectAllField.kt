package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** 누르면 값이 모두 선택되는 입력칸의 상태와 동작. */
class SelectAllField(
    val value: TextFieldValue,
    val onValueChange: (TextFieldValue) -> Unit,
    val onFocusChange: (Boolean) -> Unit,
    /** 입력칸에 넘겨야 이미 쓰고 있는 칸을 다시 눌러도 모두 선택된다. */
    val interactionSource: MutableInteractionSource
)

/** [text]는 바깥에서 관리하고, 여기서는 커서와 선택 영역만 들고 있는다. */
@Composable
fun rememberSelectAllField(text: String, onTextChange: (String) -> Unit): SelectAllField {
    var typed by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    var isFocused by remember { mutableStateOf(false) }
    val latestText by rememberUpdatedState(text)
    val value = typed.following(text)
    val interactions = remember { MutableInteractionSource() }
    suspend fun selectAll() {
        // 누른 자리에 커서를 두는 기본 동작이 끝난 다음에 선택해야 풀리지 않는다.
        withFrameNanos {}
        val current = typed.following(latestText)
        typed = current.copy(selection = TextRange(0, current.text.length))
    }
    LaunchedEffect(isFocused) { if (isFocused) selectAll() }
    LaunchedEffect(interactions) {
        interactions.interactions.collect { if (it is PressInteraction.Release) selectAll() }
    }
    return SelectAllField(
        value = value,
        onValueChange = {
            typed = it
            if (it.text != text) onTextChange(it.text)
        },
        onFocusChange = { isFocused = it },
        interactionSource = interactions
    )
}

/** 바깥 글자가 친 글자와 다르면(130 → 1:30, 버튼으로 바꾼 값) 바깥 글자를 따르고 커서를 끝에 둔다. */
internal fun TextFieldValue.following(text: String): TextFieldValue =
    if (this.text == text) this else TextFieldValue(text, TextRange(text.length))
