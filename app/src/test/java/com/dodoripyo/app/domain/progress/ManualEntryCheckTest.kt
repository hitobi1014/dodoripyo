package com.dodoripyo.app.domain.progress

import com.dodoripyo.app.domain.model.DoneSet
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.ManualEntry
import com.dodoripyo.app.domain.model.ManualItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val NOW = 1_000_000L

class ManualEntryCheckTest {
    private fun entry(minutes: Int, startedAt: Long = 0, items: List<ManualItem> = emptyList()) =
        ManualEntry("flute", startedAt, minutes, items, "")

    @Test
    fun `하루 600분까지 저장한다`() {
        assertNull(checkManualEntry(entry(599), 0, NOW))
        assertNull(checkManualEntry(entry(600), 0, NOW))
        assertEquals(ManualEntryError.DAILY_LIMIT, checkManualEntry(entry(601), 0, NOW))
    }

    @Test
    fun `그날 이미 있는 시간을 더해 본다`() {
        assertNull(checkManualEntry(entry(30), 570 * 60, NOW))
        assertEquals(ManualEntryError.DAILY_LIMIT, checkManualEntry(entry(31), 570 * 60, NOW))
    }

    @Test
    fun `미래 시각은 거부한다`() {
        assertNull(checkManualEntry(entry(30, startedAt = NOW), 0, NOW))
        assertEquals(ManualEntryError.FUTURE, checkManualEntry(entry(30, startedAt = NOW + 1), 0, NOW))
    }

    @Test
    fun `총 시간이 없거나 시간 세트가 더 길면 거부한다`() {
        val long = ManualItem("tone", ItemType.TIME, listOf(DoneSet(61, null)))
        val reps = ManualItem("scale", ItemType.REPS, listOf(DoneSet(999, null)))

        assertEquals(ManualEntryError.NO_DURATION, checkManualEntry(entry(0), 0, NOW))
        assertEquals(ManualEntryError.SETS_LONGER_THAN_TOTAL, checkManualEntry(entry(1, items = listOf(long)), 0, NOW))
        assertNull(checkManualEntry(entry(1, items = listOf(reps)), 0, NOW))
    }
}
