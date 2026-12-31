package com.dodoripyo.app.feature.widget

import com.dodoripyo.app.domain.model.AccentColor
import com.dodoripyo.app.domain.model.AppSettings
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.progress.LevelIcon
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetUiStateTest {
    private fun state(
        vararg records: PracticeRecord,
        now: String = "2026-03-10T12:00:00Z",
        isPracticing: Boolean = false,
        settings: AppSettings = AppSettings()
    ) = widgetUiState(records.toList(), settings, isPracticing, Clock.fixed(Instant.parse(now), ZoneOffset.UTC))

    private fun record(day: Int, minutes: Int) = PracticeRecord(
        id = "$day",
        instrumentId = "i",
        startedAt = Instant.parse("2026-03-%02dT09:00:00Z".format(day)).toEpochMilli(),
        activeSeconds = minutes * 60,
        routineCompleted = false,
        memo = null,
        items = emptyList()
    )

    @Test
    fun `기록이 없어도 첫 악기가 졸고 있다`() {
        val state = state()

        assertEquals(LevelIcon.TRIANGLE, state.character.icon)
        assertFalse(state.isAwake)
        assertEquals(0, state.streak)
        assertEquals(List(7) { 0 }, state.week.map { it.level })
    }

    @Test
    fun `오늘 연습하면 깨어나고 자정이 지나면 다시 존다`() {
        val records = arrayOf(record(10, 30), record(9, 60))

        val today = state(*records)
        assertTrue(today.isAwake)
        assertEquals(2, today.streak)
        assertEquals(listOf(0, 0, 0, 0, 0, 4, 3), today.week.map { it.level })

        val tomorrow = state(*records, now = "2026-03-11T00:00:00Z")
        assertFalse(tomorrow.isAwake)
        assertEquals(2, tomorrow.streak)
        assertEquals(listOf(0, 0, 0, 0, 4, 3, 0), tomorrow.week.map { it.level })
    }

    @Test
    fun `연습 중이면 깨어 있고 고른 악기와 색을 따른다`() {
        val settings = AppSettings(accent = AccentColor.CYAN, homeIcon = LevelIcon.TRIANGLE)
        val state = state(record(9, 600), isPracticing = true, settings = settings)

        assertTrue(state.isAwake)
        assertEquals(LevelIcon.TRIANGLE, state.character.icon)
        assertEquals(AccentColor.CYAN, state.accent)
    }
}
