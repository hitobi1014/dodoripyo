package com.dodoripyo.app

import android.Manifest
import android.os.Build
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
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

/** 연습 시간이 가거나 메트로놈이 울리는 동안에만 화면을 켜 둔다. */
@HiltAndroidTest
class KeepScreenOnTest {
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
    fun screenStaysOnOnlyWhilePracticeTimeRuns() {
        hilt.inject()
        runBlocking { prepare() }

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            click(hasText(context.getString(R.string.log_start_routine)))
            scenario.waitForKeepScreenOn(false)
            click(hasText("아침 기본기"))
            scenario.waitForKeepScreenOn(true)

            click(hasContentDescription(context.getString(R.string.session_pause)))
            scenario.waitForKeepScreenOn(false)
            click(hasContentDescription(context.getString(R.string.session_resume)))
            scenario.waitForKeepScreenOn(true)

            // 접으면 연습은 계속되지만 화면은 기기 설정대로 꺼진다.
            click(hasContentDescription(context.getString(R.string.session_collapse)))
            scenario.waitForKeepScreenOn(false)
        }
    }

    @Test
    fun screenStaysOnOnlyWhileMetronomeTabPlays() {
        hilt.inject()
        runBlocking { prepare() }
        // 재생할 때 알림 권한 창이 뜨지 않게 한다.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            click(hasText(context.getString(R.string.tab_metronome)))
            scenario.waitForKeepScreenOn(false)
            click(hasContentDescription(context.getString(R.string.metronome_play)))
            scenario.waitForKeepScreenOn(true)
            click(hasContentDescription(context.getString(R.string.metronome_stop)))
            scenario.waitForKeepScreenOn(false)
        }
    }

    private suspend fun prepare() {
        settings.markNotificationPermissionAsked()
        database.instrumentDao().insert(instrument())
        database.itemCategoryDao().insert(category())
        database.practiceItemDao().insert(practiceItem())
        database.routineDao().insert(routine())
        database.routineItemDao().insert(routineItem())
    }

    private fun click(matcher: SemanticsMatcher) {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(matcher).performClick()
    }

    private fun ActivityScenario<MainActivity>.waitForKeepScreenOn(expected: Boolean) {
        compose.waitUntil(TIMEOUT_MS) {
            var isOn = false
            onActivity { isOn = it.window.decorView.hasKeepScreenOn() }
            isOn == expected
        }
    }

    private fun View.hasKeepScreenOn(): Boolean = keepScreenOn ||
        (this is ViewGroup && (0 until childCount).any { getChildAt(it).hasKeepScreenOn() })
}
