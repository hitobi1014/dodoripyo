package com.dodoripyo.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TIMEOUT_MS = 5_000L

/** 설정에서 의견 창을 열고 쓴다. 실제 서버로 보내지 않도록 [보내기]가 전송까지 가는 경우는 다루지 않는다. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class FeedbackFlowTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private fun string(id: Int, vararg args: Any) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    @Test
    fun draftSurvivesClosingAndWrongEmailIsNotSent() {
        hilt.inject()

        ActivityScenario.launch(MainActivity::class.java).use {
            node(hasText(string(R.string.tab_profile))).performClick()
            node(hasContentDescription(string(R.string.settings_title))).performClick()
            openFeedback()
            node(hasText(string(R.string.feedback_send))).assertIsNotEnabled()

            input(R.string.feedback_content_bug).performTextInput("소리가 끊겨요")
            node(hasText(string(R.string.feedback_send))).assertIsEnabled()

            node(hasContentDescription(string(R.string.back))).performScrollTo().performClick()
            openFeedback()
            node(hasText("소리가 끊겨요"))

            input(R.string.feedback_email).performScrollTo().performTextInput("me")
            node(hasText(string(R.string.feedback_send))).performScrollTo().performClick()
            node(hasText(string(R.string.feedback_email_invalid)))
        }
    }

    private fun openFeedback() {
        node(hasText(string(R.string.feedback_title))).performScrollTo().performClick()
        node(hasText(string(R.string.feedback_type_improvement)))
    }

    private fun input(label: Int) = node(hasText(string(label)) and hasSetTextAction())

    private fun node(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return compose.onAllNodes(matcher).onFirst()
    }
}
