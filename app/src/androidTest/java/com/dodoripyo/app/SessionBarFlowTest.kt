package com.dodoripyo.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.routine
import com.dodoripyo.app.core.database.routineItem
import com.dodoripyo.app.data.repository.SettingsRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

private const val TIMEOUT_MS = 5_000L

/** 연습 중 어느 탭에서든 이어서 하기 바로 돌아가고, 접으면 보던 탭으로 온다. */
@HiltAndroidTest
class SessionBarFlowTest {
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
    fun barStaysOnEveryTabAndReturnsToTheTab() {
        hilt.inject()
        runBlocking { prepare() }
        val bar = hasText(context.getString(R.string.session_continue))
        val collapse = hasContentDescription(context.getString(R.string.session_collapse))

        ActivityScenario.launch(MainActivity::class.java).use {
            click(hasText(context.getString(R.string.log_start_routine)))
            click(hasText("아침 기본기"))
            click(collapse)

            listOf(R.string.tab_library, R.string.tab_profile, R.string.tab_log, R.string.tab_metronome).forEach {
                // 화면 제목과 겹치지 않게 누를 수 있는 탭만 찾는다.
                click(hasText(context.getString(it)) and isTab)
                waitFor(bar)
            }

            click(bar)
            click(collapse)
            // 바를 눌렀던 메트로놈 탭으로 돌아온다.
            waitFor(hasContentDescription(context.getString(R.string.metronome_play)))
            waitFor(bar)
        }
    }

    private val isTab = isSelectable()

    private suspend fun prepare() {
        settings.markNotificationPermissionAsked()
        database.instrumentDao().insert(instrument())
        database.itemCategoryDao().insert(category())
        database.practiceItemDao().insert(practiceItem())
        database.routineDao().insert(routine())
        database.routineItemDao().insert(routineItem())
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    private fun click(matcher: SemanticsMatcher) {
        waitFor(matcher)
        compose.onNode(matcher).performClick()
    }
}
