package com.dodoripyo.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SetToCompleteTest {
    private fun set(id: String, isDone: Boolean) = SessionSet(id, target = 3, actual = 3, isDone = isDone)

    private fun entry(id: String, vararg sets: SessionSet) = SessionEntry(
        id = id,
        itemId = id,
        name = id,
        type = ItemType.TIME,
        restSeconds = 0,
        activeSeconds = 0,
        sets = sets.toList()
    )

    private fun session(vararg entries: SessionEntry, index: Int = 0, timerSetId: String? = null) = ActiveSession(
        id = "session",
        instrumentId = "instrument",
        routineId = null,
        clock = SessionClock(
            startedAt = 0,
            itemStartedAt = 0,
            currentIndex = index,
            setTimerSetId = timerSetId,
            setTimerEndsAt = timerSetId?.let { 1_000L }
        ),
        entries = entries.toList()
    )

    @Test
    fun `지금 항목에서 안 끝낸 첫 세트를 고른다`() {
        val first = entry("a", set("a1", false))
        val second = entry("b", set("b1", true), set("b2", false), set("b3", false))
        assertEquals("b2", session(first, second, index = 1).setToComplete?.id)
    }

    @Test
    fun `타이머가 도는 세트가 있으면 그 세트를 고른다`() {
        val entry = entry("a", set("a1", false), set("a2", false))
        assertEquals("a2", session(entry, timerSetId = "a2").setToComplete?.id)
    }

    @Test
    fun `모두 끝냈거나 세트가 없으면 고를 세트가 없다`() {
        assertNull(session(entry("a", set("a1", true)), entry("b", set("b1", false))).setToComplete)
        assertNull(session(entry("a")).setToComplete)
        assertNull(session().setToComplete)
    }
}
