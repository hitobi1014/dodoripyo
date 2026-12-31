package com.dodoripyo.app.feature.profile

import com.dodoripyo.app.domain.model.DoneSet
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.model.PracticedItem
import com.dodoripyo.app.domain.progress.Achievement
import com.dodoripyo.app.domain.progress.AchievementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ProfileUiStateTest {
    private val instruments = listOf(Instrument("flute", "f", 0), Instrument("piano", "p", 0))

    private fun record(instrumentId: String, seconds: Int) = PracticeRecord(
        id = "$instrumentId$seconds",
        instrumentId = instrumentId,
        startedAt = 0L,
        activeSeconds = seconds,
        routineCompleted = false,
        memo = null,
        items = listOf(PracticedItem("id", "scale", ItemType.REPS, 2, seconds, listOf(DoneSet(5, null))))
    )

    @Test
    fun `전체 레벨, 누적 연습, 악기별 레벨, 업적을 만든다`() {
        val state = profileUiState(
            records = listOf(record("flute", 30 * 60 + 40), record("piano", 20 * 60 + 40)),
            instruments = instruments,
            defaultId = "piano",
            achievements = listOf(Achievement(AchievementType.entries.first(), null))
        )

        assertEquals(50, state.level.xp)
        assertEquals(51, state.totalMinutes)
        assertEquals(2, state.sessionCount)
        assertEquals(listOf(30 + 10, 20 + 10), state.instruments.map { it.progress.xp })
        assertEquals("piano", state.defaultInstrumentId)
        assertEquals(AchievementType.entries.size, state.badges.size)
        assertEquals(1, state.badges.first().count)
    }

    @Test
    fun `기본 악기를 정하지 않았으면 첫 악기를 기본으로 본다`() {
        val state = profileUiState(emptyList(), instruments, null, emptyList())

        assertEquals("flute", state.defaultInstrumentId)
    }

    @Test
    fun `기록과 악기가 없으면 첫 레벨과 잠긴 업적이다`() {
        val state = profileUiState(emptyList(), emptyList(), null, emptyList())

        assertFalse(state.isLoading)
        assertEquals(1, state.level.level)
        assertEquals(1, state.metCount)
        assertEquals(26, state.seatCount)
        assertEquals(0, state.totalMinutes)
        assertEquals(0, state.badges.sumOf { it.count })
    }
}
