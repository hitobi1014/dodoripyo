package com.dodoripyo.app.feature.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SetMotionTest {
    @Test
    fun `모두 완료하면 위에서부터 이어지고 여섯째부터는 함께 완료된다`() {
        val stagger = CompletionStagger()
        stagger.update(listOf("1"))
        val all = (1..8).map { "$it" }

        stagger.update(all)

        assertEquals(listOf(0, 0, 40, 80, 120, 160, 200, 200), all.map(stagger::delayOf))
    }

    @Test
    fun `처음 그리거나 하나씩 끝낼 때는 기다리지 않는다`() {
        val stagger = CompletionStagger()
        stagger.update(listOf("1", "2", "3"))
        assertEquals(0, stagger.delayOf("3"))

        stagger.update(listOf("1", "2", "3", "4"))
        assertEquals(0, stagger.delayOf("4"))
    }

    @Test
    fun `지운 줄은 접히는 동안 제자리에 남는다`() {
        assertEquals(listOf("a", "b", "c"), mergeRemoved(listOf("a", "b", "c"), listOf("a", "c")))
        assertEquals(listOf("a", "b"), mergeRemoved(listOf("a", "b"), listOf("b")))
        assertEquals(listOf("a", "b", "c", "d"), mergeRemoved(listOf("a", "b", "c"), listOf("a", "d")))
        assertEquals(listOf("a", "b"), mergeRemoved(listOf("a", "b"), emptyList()))
    }

    @Test
    fun `밑줄은 미는 만큼 옆 탭으로 가고 길이가 바뀐다`() {
        val tabs = listOf(TabBounds(0, 100), TabBounds(100, 60))

        assertEquals(TabBounds(0, 100), tabUnderline(tabs, 0f))
        assertEquals(TabBounds(50, 80), tabUnderline(tabs, 0.5f))
        assertEquals(TabBounds(100, 60), tabUnderline(tabs, 1f))
        // 끝에서 더 밀거나 항목이 줄어든 순간에도 벗어나지 않는다.
        assertEquals(TabBounds(100, 60), tabUnderline(tabs, 1.3f))
        assertEquals(TabBounds(0, 100), tabUnderline(tabs, -0.2f))
        assertNull(tabUnderline(emptyList(), 0f))
    }

    @Test
    fun `휴식 바탕은 남은 시간만큼 차 있다`() {
        assertEquals(1f, restFraction(60_000, 60), 0f)
        assertEquals(0.5f, restFraction(30_000, 60), 0f)
        assertEquals(0f, restFraction(0, 60), 0f)
        // +15초로 처음보다 길어진 경우.
        assertEquals(1f, restFraction(70_000, 60), 0f)
    }

    @Test
    fun `저장 화면은 순서대로 나오고 2초 안에 끝난다`() {
        val full = SavedTimeline(hasLevelUp = true, hasMore = true)
        val stages = listOf(full.xp, full.bar, full.levelUp, full.more)

        assertEquals(stages.drop(1).map { it.start }, stages.dropLast(1).map { it.end })
        assertEquals(2_000, full.total)
        assertEquals(1_100, SavedTimeline(hasLevelUp = false, hasMore = false).total)
    }
}
