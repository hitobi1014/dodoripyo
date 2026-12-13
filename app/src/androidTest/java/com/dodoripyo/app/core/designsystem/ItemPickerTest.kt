package com.dodoripyo.app.core.designsystem

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.domain.model.ItemCategory
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ItemPickerTest {
    @get:Rule
    val compose = createComposeRule()

    private val item = PracticeItem("scale", "basics", "Scale", ItemType.TIME, listOf(600))
    private val groups = listOf(ItemGroup(ItemCategory("basics", "Basics", false, 1), listOf(item)))

    @Test
    fun picksItemThroughCategory() {
        var picked: PracticeItem? = null
        compose.setContent { ItemPickerContent(groups, onPick = { picked = it }) }

        compose.onNodeWithText("Basics").performClick()
        compose.onNodeWithText("시간형 · 10분").assertIsDisplayed()
        compose.onNodeWithText("Scale").performClick()

        assertEquals(item, picked)
    }
}
