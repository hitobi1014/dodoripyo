package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.DoneSet
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.model.PracticedItem
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemHistoryTest {
    private fun row(itemId: String, vararg sets: DoneSet) =
        PracticedItem(itemId, itemId, ItemType.REPS, 1, 60, sets.toList())

    private fun record(id: String, vararg items: PracticedItem) =
        PracticeRecord(id, "flute", 0, 60, false, null, items = items.toList())

    @Test
    fun `세션별로 합치고 BPM이 있는 바로 전 기록과 비교한다`() {
        val records = listOf(
            record("c", row("a", DoneSet(5, 84)), row("a", DoneSet(3, 90))),
            record("b", row("a", DoneSet(2, null))),
            record("other", row("z", DoneSet(9, 200))),
            record("a", row("a", DoneSet(5, 80)))
        )

        val entries = itemHistory(records, "a", mapOf("flute" to "f")) { LocalDate.of(2026, 3, 1) }

        assertEquals(listOf("c", "b", "a"), entries.map { it.sessionId })
        assertEquals(listOf(90, null, 80), entries.map { it.maxBpm })
        assertEquals(listOf(10, null, null), entries.map { it.bpmChange })
        assertEquals(listOf(8, 2, 5), entries.map { it.total })
        assertEquals(120, entries.first().seconds)
    }
}
