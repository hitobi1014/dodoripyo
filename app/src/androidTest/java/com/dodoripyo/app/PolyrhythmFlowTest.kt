package com.dodoripyo.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.song
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.Polyrhythm
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TIMEOUT_MS = 5_000L

/** 메트로놈 탭에서 폴리리듬을 고르고 맞춘 값이 남는지, 곡을 부르면 기본으로 돌아가는지 확인한다. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class PolyrhythmFlowTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    @Inject
    lateinit var database: AppDatabase

    @Inject
    lateinit var engine: MetronomeEngine

    @Inject
    lateinit var settings: SettingsRepository

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun string(id: Int, vararg args: Any) = context.getString(id, *args)

    @Test
    fun polyrhythmIsEditedAndLeftWhenSongIsLoaded() {
        hilt.inject()
        runBlocking {
            settings.savePolyrhythm(Polyrhythm())
            database.songDao().insert(song("canon").copy(title = "캐논", bpm = 100))
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.tab_metronome)).performClick()
            text(string(R.string.metronome_mode_poly)).performClick()
            text(string(R.string.poly_bpm_caption, 90))
            description(string(R.string.poly_ratio_description, 5, 4)).performClick()
            text(string(R.string.poly_bpm_caption, 75))
            description(string(R.string.poly_count_plus, string(R.string.poly_upper))).performScrollTo().performClick()
            description(string(R.string.poly_boxes_description, 6, 4))
            compose.onNode(hasText(string(R.string.metronome_load_song))).assertDoesNotExist()

            waitUntil { settings.polyrhythm.first().upper.count == 6 }
            assertEquals(4, engine.state.value.polyrhythm.lower.count)

            text(string(R.string.tab_library)).performClick()
            text("캐논").performClick()
            text(string(R.string.metronome_load_song))
            waitUntil { !settings.polyrhythm.first().isSelected }
            assertFalse(engine.state.value.polyrhythm.isSelected)
            assertEquals(100, engine.state.value.settings.bpm)
        }
    }

    private fun waitUntil(condition: suspend () -> Boolean) =
        compose.waitUntil(TIMEOUT_MS) { runBlocking { condition() } }

    private fun text(value: String) = node(hasText(value))

    private fun description(value: String) = node(hasContentDescription(value))

    private fun node(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return compose.onAllNodes(matcher).onFirst()
    }
}
