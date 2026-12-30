package com.dodoripyo.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Polyrhythm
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

/** 소리 선택 창에서 여러 소리를 이어서 골라도 창이 남고 값이 저장되는지 확인한다. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SoundPickerFlowTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    @Inject
    lateinit var engine: MetronomeEngine

    @Inject
    lateinit var settings: SettingsRepository

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun string(id: Int, vararg args: Any) = context.getString(id, *args)

    @Test
    fun soundsAreComparedWithoutClosingSheet() {
        hilt.inject()
        runBlocking { settings.saveMetronome(MetronomeSettings()) }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.tab_metronome)).performClick()
            text(string(R.string.metronome_sound)).performScrollTo().performClick()
            text(string(R.string.metronome_sound_sheet_hint))

            sound(R.string.metronome_sound_cowbell).performScrollTo().performClick()
            waitUntil { settings.metronome.first().sound == ClickSound.COWBELL }
            sound(R.string.metronome_sound_marimba).performScrollTo().performClick()
            waitUntil { settings.metronome.first().sound == ClickSound.MARIMBA }

            sound(R.string.metronome_sound_marimba).assertIsSelected()
            assertEquals(ClickSound.MARIMBA, engine.state.value.settings.sound)
        }
    }

    @Test
    fun polyrhythmLinesKeepTheirOwnSound() {
        hilt.inject()
        runBlocking { settings.savePolyrhythm(Polyrhythm(isSelected = true)) }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.tab_metronome)).performClick()
            val upper = string(R.string.poly_upper)
            val current = string(R.string.poly_sound_description, upper, string(R.string.metronome_sound_click))
            description(current).performScrollTo().performClick()
            text(string(R.string.poly_sound_title, upper))
            sound(R.string.metronome_sound_hihat).performScrollTo().performClick()

            waitUntil { settings.polyrhythm.first().upper.sound == ClickSound.HIHAT }
            assertEquals(ClickSound.WOOD, engine.state.value.polyrhythm.lower.sound)
            assertEquals(ClickSound.CLICK, engine.state.value.settings.sound)
        }
    }

    /** 시트 안의 소리 카드. 뒤 화면의 설정 줄에도 같은 이름이 있어 고를 수 있는 것만 찾는다. */
    private fun sound(nameRes: Int) = node(hasText(string(nameRes)) and isSelectable())

    private fun waitUntil(condition: suspend () -> Boolean) {
        compose.waitForIdle()
        compose.waitUntil(TIMEOUT_MS) { runBlocking { condition() } }
    }

    private fun text(value: String) = node(hasText(value))

    private fun description(value: String) = node(hasContentDescription(value))

    private fun node(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return compose.onAllNodes(matcher).onFirst()
    }
}
