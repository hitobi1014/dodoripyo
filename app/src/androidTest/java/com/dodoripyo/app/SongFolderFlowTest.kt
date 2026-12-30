package com.dodoripyo.app

import androidx.compose.ui.test.SemanticsNodeInteraction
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TIMEOUT_MS = 5_000L

/** 라이브러리 탭에서 즐겨찾기를 켜고, 폴더를 만들어 고른 순서대로 곡을 담는다. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SongFolderFlowTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    @Inject
    lateinit var database: AppDatabase

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun string(id: Int, vararg args: Any) = context.getString(id, *args)

    @Test
    fun songsAreStarredAndCollectedIntoFolder() {
        hilt.inject()
        runBlocking {
            database.songDao().insert(song("bee"))
            database.songDao().insert(song("canon").copy(title = "캐논", composer = "파헬벨"))
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.tab_library)).performClick()
            text("캐논")
            described(string(R.string.routine_favorite)).performClick()
            text(string(R.string.routines_favorites))
            text(string(R.string.songs_others))

            text(string(R.string.song_folder_create)).performClick()
            text(string(R.string.song_folder_field_name)).performTextInput("봄 연주회")
            text(string(R.string.save)).performClick()

            // 곡 목록에도 [곡 추가]가 있어 폴더 화면으로 넘어온 뒤에 누른다.
            text(string(R.string.song_folder_archive))
            text(string(R.string.songs_add)).performClick()
            compose.waitUntil(TIMEOUT_MS) {
                compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(hasSetTextAction()).performTextInput("ㅋㄴ")
            text("캐논").performClick()
            text(string(R.string.picker_multi_add, 1)).performClick()
            text(string(R.string.song_folder_count, 1))
        }

        runBlocking {
            assertTrue(database.songDao().observeActive().first().any { it.favorite })
            assertEquals("봄 연주회", database.songFolderDao().observeAll().first().single().name)
            assertEquals(listOf("canon"), database.songFolderDao().observeAllItems().first().map { it.songId })
        }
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
