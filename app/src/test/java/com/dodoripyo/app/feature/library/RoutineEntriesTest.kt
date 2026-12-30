package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem
import org.junit.Assert.assertEquals
import org.junit.Test

class RoutineEntriesTest {
    private val longTone = PracticeItem("long", "c", "롱톤", ItemType.TIME, listOf(300), restSeconds = 30)
    private val scale = PracticeItem("scale", "c", "스케일", ItemType.REPS, listOf(5, 3))
    private val etude = PracticeItem("etude", "c", "에튀드", ItemType.REPS, listOf(1))
    private var nextId = 0

    private fun newId() = "e${nextId++}"

    @Test
    fun `고른 순서대로 맨 뒤에 붙고 항목 기본값을 복사한다`() {
        val entries = listOf(newEntry("first", scale)).withItems(listOf(etude, longTone), ::newId)

        assertEquals(listOf("scale", "etude", "long"), entries.map { it.itemId })
        assertEquals(listOf(300), entries.last().targets)
        assertEquals(30, entries.last().restSeconds)
    }

    @Test
    fun `이미 담은 항목도 새 칸으로 다시 담는다`() {
        val entries = listOf(newEntry("first", scale)).withItems(listOf(scale), ::newId)

        assertEquals(listOf("scale", "scale"), entries.map { it.itemId })
        assertEquals(2, entries.map { it.id }.toSet().size)
    }
}
