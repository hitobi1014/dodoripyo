package com.dodoripyo.app

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.song
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TIMEOUT_MS = 5_000L

/** 라이브러리의 검색창은 늘 보이고, 곡과 연습 항목을 오가도 검색어가 남는다. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class LibrarySearchFlowTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    @Inject
    lateinit var database: AppDatabase

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun string(id: Int, vararg args: Any) = context.getString(id, *args)

    @Test
    fun searchFieldStaysAndKeepsQueryAcrossSegments() {
        hilt.inject()
        runBlocking {
            database.songDao().insert(song("bee"))
            database.songDao().insert(song("canon").copy(title = "캐논", composer = "파헬벨"))
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.tab_library)).performClick()
            text("캐논")
            text(string(R.string.song_folder_create))
            text(string(R.string.songs_search_hint))

            compose.onNode(hasSetTextAction()).performTextInput("ㅋㄴ")
            text("캐논")
            gone(song("bee").title)
            gone(string(R.string.song_folder_create))

            text(string(R.string.segment_items)).performClick()
            text(string(R.string.items_empty_filtered))
            compose.onNode(hasSetTextAction()).assertTextContains("ㅋㄴ")

            text(string(R.string.segment_books)).performClick()
            compose.onNode(hasSetTextAction()).assertDoesNotExist()

            text(string(R.string.segment_songs)).performClick()
            compose.onNode(hasSetTextAction()).assertTextContains("ㅋㄴ")
            described(string(R.string.search_clear)).performClick()
            text(song("bee").title)
            text(string(R.string.song_folder_create))
            text(string(R.string.songs_search_hint))
        }
    }

    private fun gone(value: String) {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(hasText(value)).fetchSemanticsNodes().isEmpty() }
    }

    private fun text(value: String): SemanticsNodeInteraction {
        val matcher = hasText(value)
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return compose.onAllNodes(matcher).onFirst()
    }

    private fun described(value: String): SemanticsNodeInteraction {
        val matcher = hasContentDescription(value)
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return compose.onAllNodes(matcher).onFirst()
    }
}
