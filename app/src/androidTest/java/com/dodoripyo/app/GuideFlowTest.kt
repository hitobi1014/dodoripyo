package com.dodoripyo.app

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.Guide
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TIMEOUT_MS = 5_000L

/** 첫 사용 안내는 화면마다 한 번만 나오고, 건너뛰어도 다시 나오지 않는다. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class GuideFlowTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    @Inject
    lateinit var database: AppDatabase

    @Inject
    lateinit var settings: SettingsRepository

    private fun string(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun guidesShowOncePerScreen() {
        hilt.inject()
        runBlocking {
            database.instrumentDao().insert(instrument())
            settings.resetGuides()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            // 기록 화면은 끝까지 본다. 기록이 없어 잔디 안내는 건너뛴다.
            listOf(R.string.guide_log_welcome, R.string.guide_log_start, R.string.guide_log_recent).forEach {
                text(it)
                text(R.string.guide_next).performClick()
            }
            text(R.string.guide_log_tabs)
            text(R.string.guide_done).performClick()
            waitForSeen(setOf(Guide.LOG))

            // 라이브러리는 첫 장에서 건너뛴다.
            text(R.string.tab_library).performClick()
            text(R.string.guide_library_tabs)
            text(R.string.guide_skip).performClick()
            waitForSeen(Guide.entries.toSet())

            text(R.string.tab_log).performClick()
            text(R.string.log_start_free)
            assertEquals(0, compose.onAllNodes(hasText(string(R.string.guide_next))).fetchSemanticsNodes().size)
        }
    }

    private fun waitForSeen(guides: Set<Guide>) = compose.waitUntil(TIMEOUT_MS) {
        runBlocking { settings.seenGuides.first() } == guides
    }

    private fun text(id: Int): SemanticsNodeInteraction {
        val matcher = hasText(string(id))
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return compose.onAllNodes(matcher).onFirst()
    }
}
