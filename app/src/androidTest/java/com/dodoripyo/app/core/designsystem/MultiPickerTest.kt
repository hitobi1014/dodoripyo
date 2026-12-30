package com.dodoripyo.app.core.designsystem

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MultiPickerTest {
    @get:Rule
    val compose = createComposeRule()

    private val options = listOf("왕벌의 비행", "캐논", "녹턴").map {
        MultiPickerOption(id = it, title = it, detail = { "" }, isAdded = it == "캐논")
    }

    @Test
    fun selectionAndOrderSurviveSearch() {
        var picked = emptyList<String>()
        compose.setContent {
            DODORIPYOTheme {
                MultiPickerContent("제목", "안내", "이름", options, "없음", { "${it}개 추가" }, { picked = it })
            }
        }

        compose.onNodeWithText("녹턴").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("ㅇㅂㅇ")
        compose.onNodeWithText("녹턴").assertDoesNotExist()
        compose.onNodeWithText("왕벌의 비행").performClick()
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.onNodeWithText("담김").assertIsDisplayed()
        compose.onNodeWithText("캐논").performClick()
        compose.onNodeWithText("3개 추가").performClick()

        assertEquals(listOf("녹턴", "왕벌의 비행", "캐논"), picked)
    }
}
