package com.dodoripyo.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.entity.SessionStatus
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.routine
import com.dodoripyo.app.core.database.routineItem
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.feature.session.ITEM_CARD_TAG
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val TIMEOUT_MS = 5_000L

/** 루틴 시작부터 요약 저장까지. 시간은 [FakeClock]을 넘긴 만큼만 흐른다. */
@HiltAndroidTest
class PracticeFlowTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    @Inject
    lateinit var database: AppDatabase

    @Inject
    lateinit var clock: FakeClock

    @Inject
    lateinit var settings: SettingsRepository

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun string(id: Int, vararg args: Any) = context.getString(id, *args)

    @Test
    fun routinePracticeIsSavedAndShownInTheLog() {
        hilt.inject()
        runBlocking { prepare() }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.log_start_routine)).performClick()
            text("아침 기본기").performClick()
            text("00:00:00")

            // 10분 뒤 첫 세트를 끝내면 그때부터 30초를 쉰다.
            clock.advanceSeconds(600)
            text("00:10:00")
            described(string(R.string.session_check, 1)).performClick()
            text("00:30")
            clock.advanceSeconds(10)
            text("00:20")

            // 안 끝낸 세트가 있으면 다음 버튼은 없지만 밀어서 넘어갈 수 있다.
            assertTrue(
                compose.onAllNodes(hasText(string(R.string.session_next, "스케일"))).fetchSemanticsNodes().isEmpty()
            )
            val y = itemCard("롱톤").fetchSemanticsNode().boundsInRoot.center.y
            compose.onRoot().performTouchInput { swipe(Offset(width * 0.9f, y), Offset(width * 0.1f, y)) }
            text(string(R.string.session_progress, 2, 2))
            itemCard("스케일")
            clock.advanceSeconds(300)
            text("00:15:10")
            text(string(R.string.session_finish)).performClick()

            text(string(R.string.summary_title))
            text(string(R.string.summary_incomplete, 3))
            text(string(R.string.duration_minutes, 15))
            text(string(R.string.summary_set_count, 1))
            // 요약을 보는 동안에는 시간이 흐르지 않는다.
            clock.advanceSeconds(120)
            text(string(R.string.summary_save)).performClick()

            // 저장하면 얻은 XP와 새 업적을 보여 준다.
            described(string(R.string.saved_xp, 15))
            text(string(R.string.saved_badge, string(R.string.achievement_first_session)))
            text(string(R.string.saved_done)).performClick()

            // 저장하고 돌아오면 최근 기록이 바로 보인다.
            text(string(R.string.log_recent))
            text(string(R.string.log_recent_line, string(R.string.log_today), "플루트", 15))
            // 레벨과 업적은 프로필 탭에 있다.
            text(string(R.string.tab_profile)).performClick()
            text(string(R.string.home_xp, 15, 55))
            described(string(R.string.badge_earned, string(R.string.achievement_first_session)))
            text(string(R.string.tab_log)).performClick()

            runBlocking {
                val session = database.practiceSessionDao().observeAll().first().single()
                assertEquals(SessionStatus.DONE, session.status)
                assertEquals(910, session.activeSeconds)
                assertEquals(1, database.setLogDao().getBySession(session.id).size)
                val items = database.sessionItemDao().getBySession(session.id)
                assertEquals(listOf(610, 300), items.map { it.activeSeconds })
            }

            openRecordAndDelete()
        }

        runBlocking {
            assertTrue(database.practiceSessionDao().observeAll().first().isEmpty())
            assertEquals(1, database.achievementDao().observeAll().first().size)
        }
    }

    // 최근 기록 → 상세 → 항목별 이전 기록을 보고 지운다.
    private fun openRecordAndDelete() {
        text(string(R.string.log_recent_line, string(R.string.log_today), "플루트", 15)).performScrollTo().performClick()
        text(string(R.string.detail_title))
        text("롱톤").performClick()
        text(string(R.string.record_set_line, 1, string(R.string.record_reps, 3)))
        described(string(R.string.back)).performClick()
        text(string(R.string.detail_delete)).performScrollTo().performClick()
        text(string(R.string.detail_delete_confirm)).performClick()
        text(string(R.string.home_empty_title))
    }

    private suspend fun prepare() {
        // 알림 권한 창이 흐름을 가리지 않게 이미 물어본 것으로 둔다.
        settings.markNotificationPermissionAsked()
        database.instrumentDao().insert(instrument())
        database.itemCategoryDao().insert(category())
        database.practiceItemDao().insert(practiceItem())
        database.practiceItemDao().insert(practiceItem("second").copy(name = "스케일"))
        database.routineDao().insert(routine())
        database.routineItemDao().insert(routineItem())
        database.routineItemDao().insert(routineItem("r2").copy(itemId = "second", sortOrder = 1))
    }

    // DB를 거쳐 화면이 바뀌므로 나타날 때까지 기다린다.
    private fun text(value: String): SemanticsNodeInteraction {
        val matcher = hasText(value)
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return compose.onNode(matcher)
    }

    /** 항목 이름은 위쪽 탭에도 있어 카드로 찾는다. */
    private fun itemCard(name: String): SemanticsNodeInteraction {
        val matcher = hasTestTag(ITEM_CARD_TAG) and hasAnyDescendant(hasText(name))
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return compose.onAllNodes(matcher).onFirst()
    }

    private fun described(value: String): SemanticsNodeInteraction {
        val matcher = hasContentDescription(value)
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return compose.onNode(matcher)
    }
}
