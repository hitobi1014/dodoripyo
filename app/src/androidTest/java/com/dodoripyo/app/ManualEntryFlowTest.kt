package com.dodoripyo.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.data.repository.SettingsRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

private const val TIMEOUT_MS = 5_000L

/** 지난 연습 추가: 길이를 고르고 항목을 더해 저장한다. */
@HiltAndroidTest
class ManualEntryFlowTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    @Inject
    lateinit var database: AppDatabase

    @Inject
    lateinit var settings: SettingsRepository

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun quickMinutesAndItemAreSaved() {
        hilt.inject()
        runBlocking {
            settings.markNotificationPermissionAsked()
            database.instrumentDao().insert(instrument())
            database.itemCategoryDao().insert(category())
            database.practiceItemDao().insert(practiceItem())
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            find(hasText(string(R.string.manual_entry))).performScrollTo().performClick()
            find(hasText(string(R.string.manual_quick_minutes, 45))).performClick()
            find(hasText(string(R.string.session_add_item))).performScrollTo().performClick()
            find(hasText("기본기")).performClick()
            find(hasText("롱톤")).performClick()
            find(hasContentDescription(string(R.string.manual_remove_item, "롱톤")))
            find(hasText(string(R.string.save))).performClick()

            // 저장하면 입력 화면이 결과 화면으로 바뀐다.
            compose.waitUntil(TIMEOUT_MS) {
                compose.onAllNodes(hasText(string(R.string.manual_items))).fetchSemanticsNodes().isEmpty()
            }
            assertEquals(45 * 60, savedSeconds())
        }
    }

    private fun savedSeconds(): Int? = runBlocking {
        database.practiceSessionDao().observeDone().first().singleOrNull()?.activeSeconds
    }

    private fun string(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun find(matcher: SemanticsMatcher) = run {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(matcher).onFirst()
    }
}
