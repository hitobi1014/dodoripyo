package com.dodoripyo.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoutineEstimateTest {
    private fun entry(type: ItemType, targets: List<Int>, average: Int? = null, archived: Boolean = false) =
        RoutineEntry("e", "i", "n", type, targets, 30, archived, average)

    @Test
    fun `시간형은 세트 시간과 휴식을 더한다`() {
        assertEquals(630, estimatedSeconds(listOf(entry(ItemType.TIME, listOf(300, 300), average = 9999))) ?: 0)
    }

    @Test
    fun `횟수형은 최근 평균에 휴식을 더하고 기록이 없으면 뺀다`() {
        val entries = listOf(entry(ItemType.REPS, listOf(5, 3, 2), average = 100), entry(ItemType.REPS, listOf(5)))

        assertEquals(160, estimatedSeconds(entries))
    }

    @Test
    fun `계산할 항목이 없으면 null이다`() {
        assertNull(estimatedSeconds(emptyList()))
        assertNull(estimatedSeconds(listOf(entry(ItemType.TIME, listOf(60), archived = true))))
    }
}
