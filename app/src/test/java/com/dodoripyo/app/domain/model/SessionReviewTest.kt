package com.dodoripyo.app.domain.model

import androidx.compose.foundation.layout.size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionReviewTest {
    private fun routine(itemId: String, vararg targets: Int, archived: Boolean = false) =
        RoutineEntry("r-$itemId", itemId, itemId, ItemType.REPS, targets.toList(), 30, archived)

    private fun entry(itemId: String, vararg targets: Int, done: Int = targets.size) = SessionEntry(
        id = "s-$itemId",
        itemId = itemId,
        name = itemId,
        type = ItemType.REPS,
        restSeconds = 45,
        activeSeconds = 0,
        sets = targets.mapIndexed { index, target -> SessionSet("$itemId$index", target, target, index < done) }
    )

    private val base = listOf(routine("a", 5, 3), routine("b", 2))

    @Test
    fun `루틴의 모든 세트를 끝내야 완주이고 더한 항목은 상관없다`() {
        assertTrue(isRoutineCompleted(base, listOf(entry("a", 5, 3), entry("b", 2), entry("c", 1, done = 0))))
        assertFalse(isRoutineCompleted(base, listOf(entry("a", 5, 3, done = 1), entry("b", 2))))
        // 세트를 지우고 끝낸 것은 완주가 아니다.
        assertFalse(isRoutineCompleted(base, listOf(entry("a", 5), entry("b", 2))))
        assertTrue(
            isRoutineCompleted(base + routine("old", 1, archived = true), listOf(entry("a", 5, 3), entry("b", 2)))
        )
        assertFalse(isRoutineCompleted(emptyList(), emptyList()))
    }

    @Test
    fun `그대로면 반영할 것이 없다`() {
        assertNull(updatedRoutineEntries(base, listOf(entry("a", 5, 3, done = 0), entry("b", 2))) { "new" })
    }

    @Test
    fun `순서와 세트와 항목 변경을 반영하고 보관한 항목 칸은 남긴다`() {
        val routine = listOf(routine("a", 5, 3), routine("old", 1, archived = true), routine("b", 2))

        val updated = requireNotNull(
            updatedRoutineEntries(routine, listOf(entry("b", 2, 2), entry("c", 4), entry("a"))) { "new" }
        )

        assertEquals(listOf("b", "old", "c"), updated.map { it.itemId })
        assertEquals(listOf("r-b", "r-old", "new"), updated.map { it.id })
        assertEquals(listOf(30, 30, 45), updated.map { it.restSeconds })
        assertEquals(listOf(2, 2), updated[0].targets)
    }

    @Test
    fun `번호를 여러 개 연습해도 루틴에는 첫 번호의 세트만 남긴다`() {
        val sets = listOf("c1" to 5, "c1" to 4, "c2" to 5, "c2" to 5).mapIndexed { index, (chapter, target) ->
            SessionSet("s$index", target, target, isDone = true, chapterId = chapter)
        }
        val entry = SessionEntry("e", "book", "롱톤", ItemType.REPS, 60, 0, sets)

        assertEquals(listOf(5, 4), entry.routineTargets)
        assertEquals(listOf(1, 2, 1, 2), sets.map { entry.setNumber(it.id) })
    }
}
