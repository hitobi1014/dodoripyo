package com.dodoripyo.app.feature.log

import com.dodoripyo.app.domain.model.DoneSet
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.model.PracticedItem
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class HomeUiStateTest {
    // 2026-03-10은 화요일이다.
    private val clock = Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC)
    private val instruments = listOf(Instrument("flute", "f", 0), Instrument("piano", "p", 0))

    private fun record(instrumentId: String, day: Int, minutes: Int) = PracticeRecord(
        id = "$instrumentId$day",
        instrumentId = instrumentId,
        startedAt = Instant.parse("2026-03-%02dT09:00:00Z".format(day)).toEpochMilli(),
        activeSeconds = minutes * 60,
        routineCompleted = false,
        memo = null,
        items = listOf(PracticedItem("id", "scale", ItemType.REPS, 2, minutes * 60, listOf(DoneSet(5, null))))
    )

    private fun state(records: List<PracticeRecord>, filter: String? = null) = homeUiState(
        HomeData(records, instruments, emptyList(), null, emptyList(), false, 10),
        pickedId = null,
        grassInstrumentId = filter,
        clock = clock
    )

    @Test
    fun `기록에서 연속일과 최근 3건을 만든다`() {
        val records = listOf(record("flute", 10, 30), record("piano", 9, 20), record("flute", 8, 10))

        val state = state(records + record("flute", 1, 5))

        assertEquals(3, state.streak)
        assertEquals(listOf("flute10", "piano9", "flute8"), state.recent.map { it.id })
        assertEquals("flute", state.selectedId)
    }

    @Test
    fun `캐릭터는 기록이 있을 때만 있고 모든 악기의 연습으로 자란다`() {
        assertNull(state(emptyList()).character)

        val character = state(listOf(record("flute", 10, 30), record("piano", 9, 30))).character

        assertEquals(60, character?.progress?.xp)
        assertEquals(true, character?.hasPracticedToday)
    }

    @Test
    fun `잔디는 일요일부터 53주이고 악기 필터는 잔디에만 적용한다`() {
        val records = listOf(record("flute", 10, 30), record("piano", 10, 20))

        val all = state(records)
        val piano = state(records, "piano")

        assertEquals(DayOfWeek.SUNDAY, all.grass.first().date.dayOfWeek)
        assertEquals(52 * 7 + 3, all.grass.size)
        assertEquals(50, all.grass.last().minutes)
        assertEquals(20, piano.grass.last().minutes)
        assertEquals(all.streak, piano.streak)
    }

    @Test
    fun `기록이 없거나 없는 악기를 고른 상태`() {
        val state = state(emptyList(), "gone")

        assertFalse(state.hasRecords)
        assertNull(state.grassInstrumentId)
        assertEquals(0, state.streak)
    }
}
