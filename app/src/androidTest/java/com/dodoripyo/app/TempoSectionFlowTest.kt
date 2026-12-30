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
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TIMEOUT_MS = 5_000L

/** 곡에 구간을 만들고 메트로놈 탭에서 구간을 골라 재생을 준비한다. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TempoSectionFlowTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    @Inject
    lateinit var database: AppDatabase

    @Inject
    lateinit var engine: MetronomeEngine

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun string(id: Int, vararg args: Any) = context.getString(id, *args)

    @Test
    fun songSectionsAreEditedAndPickedInMetronome() {
        hilt.inject()
        runBlocking { database.songDao().insert(song("canon").copy(title = "캐논", bpm = 100)) }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.tab_library)).performClick()
            node(hasContentDescription(string(R.string.songs_edit))).performClick()
            text(string(R.string.song_sections)).performScrollTo().performClick()
            text(string(R.string.section_add)).performScrollTo().performClick()
            text(string(R.string.section_row_title, 2, 100)).performScrollTo()
            text(string(R.string.save)).performScrollTo().performClick()

            text(string(R.string.section_count, 2), substring = true)
            text("캐논").performClick()
            text(string(R.string.section_position, 1, 2, 1))
            node(hasContentDescription(string(R.string.section_start_from, 2, 100))).performScrollTo().performClick()
            // 1구간이 4마디라 2구간은 5마디에서 시작한다.
            text(string(R.string.section_position, 2, 2, 5))

            text(string(R.string.section_turn_off)).performScrollTo().performClick()
            text(string(R.string.section_turn_on, 2)).performScrollTo().performClick()
            text(string(R.string.section_turn_off))
        }

        runBlocking {
            assertEquals(100, database.songDao().observeById("canon").first()?.bpm)
            assertTrue(engine.state.value.sections.isActive)
        }
    }

    private fun text(value: String, substring: Boolean = false) = node(hasText(value, substring))

    private fun node(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return compose.onAllNodes(matcher).onFirst()
    }
}
