package com.dodoripyo.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.text.TextRange
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.routine
import com.dodoripyo.app.core.database.routineItem
import com.dodoripyo.app.data.repository.SessionRepository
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

/** 연습 중에 세트와 항목을 고치는 흐름. */
@HiltAndroidTest
class SessionEditFlowTest {
    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    @Inject
    lateinit var database: AppDatabase

    @Inject
    lateinit var settings: SettingsRepository

    @Inject
    lateinit var sessions: SessionRepository

    @Inject
    lateinit var clock: FakeClock

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun string(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun sets() = runBlocking {
        val session = database.practiceSessionDao().observeAll().first().single()
        // 지금 맨 앞 항목의 세트.
        val first = database.sessionItemDao().getBySession(session.id).first()
        database.setLogDao().getBySession(session.id).filter { it.sessionItemId == first.id }.sortedBy { it.setIndex }
    }

    @Test
    fun setsAndItemsCanBeEditedWhilePracticing() {
        hilt.inject()
        runBlocking { prepare() }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.log_start_routine)).performClick()
            text("아침 기본기").performClick()
            text(string(R.string.session_set_count, 2))

            // 세트를 누르면 시트가 올라와 횟수를 고칠 수 있다.
            compose.onAllNodes(hasText(string(R.string.session_reps, 3)))[0].performClick()
            text(string(R.string.session_set_edit_title, 1))
            described(string(R.string.session_reps_plus_cd)).performClick()
            text(string(R.string.confirm)).performClick()
            compose.waitUntil(TIMEOUT_MS) { sets().first().target == 4 }
            assertEquals(listOf(4, 3), sets().map { it.target })

            // 마지막 세트를 지우고 늘린다.
            described(string(R.string.session_set_remove_last_cd)).performClick()
            text(string(R.string.session_set_count, 1))
            described(string(R.string.session_set_add_cd)).performClick()
            text(string(R.string.session_set_count, 2))

            // 전체 완료.
            described(string(R.string.session_complete_all)).performClick()
            compose.waitUntil(TIMEOUT_MS) { sets().all { it.doneAt != null } }

            // 항목을 지우면 확인을 거쳐 다음 항목으로 넘어간다.
            described(string(R.string.session_remove_item)).performClick()
            text(string(R.string.session_remove_item_confirm)).performClick()
            itemCard("스케일")
            runBlocking {
                val session = database.practiceSessionDao().observeAll().first().single()
                assertEquals(1, database.sessionItemDao().getBySession(session.id).size)
            }
            assertTrue(sets().all { it.doneAt == null })
        }
    }

    // 항목이 아주 많아도 추가 버튼은 화면 안에 계속 보여야 한다.
    @Test
    fun pickerAddButtonStaysVisibleWithManyItems() {
        hilt.inject()
        runBlocking {
            prepare()
            repeat(40) { i ->
                database.practiceItemDao().insert(practiceItem("bulk$i").copy(name = "연습 항목 $i"))
            }
            sessions.start("instrument")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.items_add)).performClick()
            // 목록 아래쪽 항목을 골라도 버튼은 그대로 보인다.
            text("연습 항목 0").performClick()
            val label = string(R.string.picker_multi_start, 1)
            text(label).assertIsDisplayed()
            val screenHeight = context.resources.displayMetrics.heightPixels
            val button = text(label).fetchSemanticsNode().boundsInRoot
            assertTrue("버튼이 화면 밖: ${button.bottom} > $screenHeight", button.bottom <= screenHeight)
        }
    }

    // 멈출 시간이 없는 빈 세션에서 일시정지 아이콘이 보이면 시간이 가는 것처럼 보인다.
    @Test
    fun pauseButtonAppearsOnlyAfterTheFirstItem() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument")
        }
        val pause = string(R.string.session_pause)

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.items_add))
            assertTrue(compose.onAllNodes(hasContentDescription(pause)).fetchSemanticsNodes().isEmpty())

            runBlocking { sessions.addItem("item") }
            described(pause).assertIsDisplayed()
        }
    }

    // 미니 메트로놈도 메트로놈 탭처럼 5씩 바꾸고, 숫자를 눌러 직접 입력한다.
    @Test
    fun miniMetronomeStepsByFiveAndAcceptsTypedBpm() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument")
            sessions.addItem("item")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            text("120")
            described(string(R.string.session_bpm_up_5)).performClick()
            text("125")
            described(string(R.string.session_bpm_down_5)).performClick()
            described(string(R.string.session_bpm_down_5)).performClick()
            text("115")

            // 숫자를 누르면 입력창이 뜬다.
            text("115").performClick()
            text(string(R.string.metronome_bpm_input_title))
            compose.onNode(hasSetTextAction()).performTextReplacement("90")
            text(string(R.string.confirm)).performClick()
            text("90")
        }
    }

    // 하단 버튼은 세트를 하나씩 끝내고, 모두 끝내면 다음 항목 버튼으로 바뀐다.
    @Test
    fun bottomButtonCompletesSetsThenMovesToTheNextItem() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument", "routine")
        }
        val complete = string(R.string.session_complete_set)
        val next = string(R.string.session_next, "스케일")

        ActivityScenario.launch(MainActivity::class.java).use {
            text(complete).performClick()
            compose.waitUntil(TIMEOUT_MS) { sets().map { it.doneAt != null } == listOf(true, false) }
            // 화면이 새 상태를 받기 전에 누르면 같은 세트를 또 완료한다.
            text(string(R.string.session_sets_done, 1, 2))
            assertTrue(compose.onAllNodes(hasText(next)).fetchSemanticsNodes().isEmpty())

            text(complete).performClick()
            text(next)
            assertTrue(sets().all { it.doneAt != null })
            assertEquals(0, currentIndex())

            text(next).performClick()
            compose.waitUntil(TIMEOUT_MS) { currentIndex() == 1 }
            text(complete)
        }
    }

    // 값 칸을 누르면 모두 선택되어, 지우지 않고 친 숫자가 값을 바꾼다.
    @Test
    fun tappingASetValueSelectsItAll() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument")
            sessions.addItem("item")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntil(TIMEOUT_MS) {
                compose.onAllNodes(hasText(string(R.string.session_reps, 3))).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onAllNodes(hasText(string(R.string.session_reps, 3)))[0].performClick()
            val field = described(string(R.string.session_value_field_cd))
            field.performClick()
            compose.waitUntil(TIMEOUT_MS) {
                field.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange] == TextRange(0, 1)
            }
            field.performTextInput("12")
            text(string(R.string.confirm)).performClick()
            compose.waitUntil(TIMEOUT_MS) { sets().first().target == 12 }
        }
    }

    // 메모는 항목 카드에서 쓰고, 적은 내용이 카드에 보인다.
    @Test
    fun memoIsWrittenAndShownOnTheItemCard() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument")
            sessions.addItem("item")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.session_memo_add)).performClick()
            text(string(R.string.session_memo_title))
            compose.onNode(hasSetTextAction()).performTextReplacement("손목 힘 빼기")
            text(string(R.string.note_save)).performClick()
            compose.waitUntil(TIMEOUT_MS) {
                compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty()
            }
            text("손목 힘 빼기").assertIsDisplayed()
        }
    }

    // 설정에서 접어 두면 접힌 채로 열리고, 접혀 있어도 BPM과 재생 버튼은 보인다.
    @Test
    fun miniMetronomeStartsCollapsedWhenTheSettingIsOff() {
        hilt.inject()
        runBlocking {
            prepare()
            settings.setMiniMetronomeExpanded(false)
            sessions.start("instrument")
            sessions.addItem("item")
        }
        val up = string(R.string.session_bpm_up_5)

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.session_bpm, 120))
            described(string(R.string.session_metronome_play))
            assertTrue(compose.onAllNodes(hasContentDescription(up)).fetchSemanticsNodes().isEmpty())

            described(string(R.string.session_metronome_expand)).performClick()
            described(up)
            described(string(R.string.session_metronome_collapse)).performClick()
            compose.waitUntil(TIMEOUT_MS) {
                compose.onAllNodes(hasContentDescription(up)).fetchSemanticsNodes().isEmpty()
            }
        }
    }

    // 펼친 메트로놈은 하단 버튼을 가리지 않아 설정을 보면서도 세트를 끝낼 수 있다.
    @Test
    fun metronomeGrowsToShowAllSettingsAndShrinksBack() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument", "routine")
        }
        val sound = string(R.string.metronome_sound)

        ActivityScenario.launch(MainActivity::class.java).use {
            described(string(R.string.session_metronome_play))
            assertTrue(compose.onAllNodes(hasText(sound)).fetchSemanticsNodes().isEmpty())

            described(string(R.string.session_metronome_open_settings)).performClick()
            text(string(R.string.session_metronome_panel_title, "롱톤", 1, 2))
            text(sound).assertIsDisplayed()
            // 곡 항목이 아니면 저장할 곡이 없다.
            assertTrue(
                compose.onAllNodes(hasText(string(R.string.session_metronome_save_to_song)))
                    .fetchSemanticsNodes().isEmpty()
            )
            described(string(R.string.session_bpm_up_5)).performClick()
            text("125")

            text(string(R.string.session_complete_set)).performClick()
            text(string(R.string.session_metronome_panel_title, "롱톤", 2, 2))
            assertEquals(listOf(true, false), sets().map { it.doneAt != null })

            described(string(R.string.session_metronome_close_settings)).performClick()
            compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(hasText(sound)).fetchSemanticsNodes().isEmpty() }
            text("125")
        }
    }

    private fun sessionCount() = runBlocking { database.practiceSessionDao().observeAll().first().size }

    @Test
    fun finishingWithoutAnyItemOffersToDiscard() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.session_finish)).performClick()
            text(string(R.string.session_nothing_message_empty))
            // 돌아가면 세션이 그대로다.
            text(string(R.string.session_nothing_back)).performClick()
            compose.waitUntil(TIMEOUT_MS) {
                compose.onAllNodes(hasText(string(R.string.session_nothing_title))).fetchSemanticsNodes().isEmpty()
            }
            assertEquals(1, sessionCount())

            text(string(R.string.session_finish)).performClick()
            text(string(R.string.session_nothing_discard)).performClick()
            compose.waitUntil(TIMEOUT_MS) { sessionCount() == 0 }
        }
    }

    @Test
    fun finishingWithItemsButNoDoneSetOffersToDiscard() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument")
            sessions.addItem("item")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.session_finish)).performClick()
            text(string(R.string.session_nothing_message_items))
            text(string(R.string.session_nothing_discard)).performClick()
            compose.waitUntil(TIMEOUT_MS) { sessionCount() == 0 }
            runBlocking { assertEquals(null, database.activeSessionStateDao().get()) }
        }
    }

    @Test
    fun finishingWithADoneSetSkipsTheDiscardQuestion() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument")
            sessions.addItem("item")
        }
        runBlocking { sessions.setDone(sets().first().id, true) }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.session_finish)).performClick()
            text(string(R.string.summary_title))
            assertTrue(
                compose.onAllNodes(hasText(string(R.string.session_nothing_title))).fetchSemanticsNodes().isEmpty()
            )
            assertEquals(1, sessionCount())
        }
    }

    // 요약에서 저장하지 않고 끝내면 확인을 거쳐 기록이 남지 않는다.
    @Test
    fun summaryCanDiscardThePracticeAfterConfirming() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument")
            sessions.addItem("item")
        }
        runBlocking { sessions.setDone(sets().first().id, true) }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.session_finish)).performClick()
            text(string(R.string.summary_discard)).performClick()
            // 취소하면 그대로 남는다.
            text(string(R.string.summary_discard_title))
            text(string(R.string.cancel)).performClick()
            compose.waitUntil(TIMEOUT_MS) {
                compose.onAllNodes(hasText(string(R.string.summary_discard_title))).fetchSemanticsNodes().isEmpty()
            }
            assertEquals(1, sessionCount())

            text(string(R.string.summary_discard)).performClick()
            text(string(R.string.summary_discard_confirm)).performClick()
            compose.waitUntil(TIMEOUT_MS) { sessionCount() == 0 }
            // 기록 홈으로 돌아온다.
            text(string(R.string.log_start_routine)).assertIsDisplayed()
            runBlocking { assertEquals(null, database.activeSessionStateDao().get()) }
        }
    }

    private fun currentIndex() = runBlocking { database.activeSessionStateDao().get()?.currentItemIndex }

    @Test
    fun swipingTheScreenMovesToTheNeighbouringItem() {
        hilt.inject()
        runBlocking { prepare() }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.log_start_routine)).performClick()
            text("아침 기본기").performClick()
            text(string(R.string.session_set_count, 2))
            assertEquals(0, currentIndex())

            // 세트 행이 아닌 항목 카드 쪽에서 왼쪽으로 밀면 다음 항목이다.
            val y = itemCard("롱톤").fetchSemanticsNode().boundsInRoot.center.y
            compose.onRoot().performTouchInput { swipe(Offset(width * 0.9f, y), Offset(width * 0.1f, y)) }
            compose.waitUntil(TIMEOUT_MS) { currentIndex() == 1 }
            text(string(R.string.session_progress, 2, 2))

            // 오른쪽으로 밀면 이전 항목으로 돌아온다.
            val y2 = itemCard("스케일").fetchSemanticsNode().boundsInRoot.center.y
            compose.onRoot().performTouchInput { swipe(Offset(width * 0.1f, y2), Offset(width * 0.9f, y2)) }
            compose.waitUntil(TIMEOUT_MS) { currentIndex() == 0 }
        }
    }

    // 위쪽 탭에서 이름을 누르면 그 항목으로 간다.
    @Test
    fun tappingATabMovesToThatItem() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument", "routine")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            itemCard("롱톤")
            compose.onNode(hasText("스케일") and isSelectable()).performClick()
            compose.waitUntil(TIMEOUT_MS) { currentIndex() == 1 }
            text(string(R.string.session_progress, 2, 2))
            itemCard("스케일")
        }
    }

    @Test
    fun progressFollowsSwipingBetweenTwoEntriesOfTheSameItem() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument")
            sessions.addItem("item")
            sessions.addItem("item")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.session_progress, 1, 2))

            val y = itemCard("롱톤").fetchSemanticsNode().boundsInRoot.center.y
            compose.onRoot().performTouchInput { swipe(Offset(width * 0.9f, y), Offset(width * 0.1f, y)) }
            text(string(R.string.session_progress, 2, 2))
            compose.onRoot().performTouchInput { swipe(Offset(width * 0.1f, y), Offset(width * 0.9f, y)) }
            text(string(R.string.session_progress, 1, 2))
        }
    }

    // 항목이 하나일 때 열린 화면에서 항목을 더한 뒤에도 밀어서 넘길 수 있어야 한다.
    @Test
    fun progressFollowsSwipingToAnItemAddedWhileTheScreenIsOpen() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument")
            sessions.addItem("item")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.session_progress, 1, 1))
            runBlocking { sessions.addItem("item") }
            text(string(R.string.session_progress, 1, 2))

            val y = itemCard("롱톤").fetchSemanticsNode().boundsInRoot.center.y
            compose.onRoot().performTouchInput { swipe(Offset(width * 0.9f, y), Offset(width * 0.1f, y)) }
            text(string(R.string.session_progress, 2, 2))
        }
    }

    // 내용이 짧아도 항목 카드는 위쪽 줄 바로 아래에 붙는다. (페이지 내용이 가운데 정렬되면 크게 벌어진다.)
    @Test
    fun itemCardSitsRightBelowTheHeader() {
        hilt.inject()
        runBlocking {
            prepare()
            sessions.start("instrument")
            sessions.addItem("item")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            val finish = text(string(R.string.session_finish)).fetchSemanticsNode().boundsInRoot
            val card = compose.onNodeWithTag(ITEM_CARD_TAG).fetchSemanticsNode().boundsInRoot
            val gapDp = (card.top - finish.bottom) / context.resources.displayMetrics.density
            assertTrue("종료 버튼과 카드 사이가 ${gapDp}dp", gapDp in 8f..40f)
        }
    }

    @Test
    fun progressFollowsSwipingInARoutineWithTheSameItemTwice() {
        hilt.inject()
        runBlocking {
            prepare()
            database.routineItemDao().update(routineItem("r2").copy(itemId = "item", sortOrder = 1))
            sessions.start("instrument", "routine")
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            text(string(R.string.session_progress, 1, 2))
            // 시간이 흐른 뒤에 넘긴다.
            clock.advanceSeconds(75)
            val y = itemCard("롱톤").fetchSemanticsNode().boundsInRoot.center.y
            compose.onRoot().performTouchInput { swipe(Offset(width * 0.9f, y), Offset(width * 0.1f, y)) }
            text(string(R.string.session_progress, 2, 2))
        }
    }

    private suspend fun prepare() {
        settings.markNotificationPermissionAsked()
        database.instrumentDao().insert(instrument())
        database.itemCategoryDao().insert(category())
        database.practiceItemDao().insert(practiceItem())
        database.practiceItemDao().insert(practiceItem("second").copy(name = "스케일"))
        database.routineDao().insert(routine())
        database.routineItemDao().insert(routineItem())
        database.routineItemDao().insert(routineItem("r2").copy(itemId = "second", sortOrder = 1))
    }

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
