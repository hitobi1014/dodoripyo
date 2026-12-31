package com.dodoripyo.app.domain.progress

import java.time.Clock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterCalculatorTest {
    // 기본 시계는 2026-03-10 09:00이다.
    private fun character(vararg sessions: SessionRecord, now: Clock = clock, chosen: LevelIcon? = null) =
        CharacterCalculator(now).character(sessions.toList(), streakMinMinutes = 10, chosenIcon = chosen)

    private fun day(date: Int, minutes: Int) = session("2026-03-%02dT08:00".format(date), minutes)

    @Test
    fun `오늘 연습하지 않았으면 평소 말을 한다`() {
        val character = character(day(9, 60))

        assertFalse(character.hasPracticedToday)
        assertEquals(CharacterComment.Daily, character.comment)
        assertEquals(2, character.progress.level)
    }

    @Test
    fun `오늘 연습했으면 오늘의 분을 말한다`() {
        val character = character(day(9, 60), day(10, 20), day(10, 5))

        assertTrue(character.hasPracticedToday)
        assertEquals(CharacterComment.DoneToday(25), character.comment)
    }

    @Test
    fun `1분이 안 되게 연습해도 1분으로 말한다`() {
        assertEquals(
            CharacterComment.DoneToday(1),
            character(day(9, 60), session("2026-03-10T08:00", seconds = 30)).comment
        )
    }

    @Test
    fun `오늘 연습으로 악기가 바뀌면 새 악기가 인사한다`() {
        // 4레벨은 195 XP부터다.
        assertEquals(CharacterComment.NewIcon, character(day(9, 190), day(10, 5)).comment)
        assertEquals(CharacterComment.DoneToday(4), character(day(9, 190), day(10, 4)).comment)
    }

    @Test
    fun `사흘을 쉬면 오랜만이라고 말한다`() {
        assertEquals(CharacterComment.Daily, character(day(7, 60)).comment)
        assertEquals(CharacterComment.Comeback, character(day(6, 60)).comment)
    }

    @Test
    fun `다음 레벨까지 15분 이하이면 남은 분을 말한다`() {
        assertEquals(CharacterComment.NearLevelUp(15), character(day(9, 40)).comment)
        assertEquals(CharacterComment.Daily, character(day(9, 39)).comment)
    }

    @Test
    fun `저녁까지 연습하지 않았고 연속 3일 이상이면 이어 가자고 말한다`() {
        val sessions = arrayOf(day(7, 30), day(8, 30), day(9, 30))
        val evening = Clock.fixed(at("2026-03-10T18:00"), SEOUL)

        assertEquals(CharacterComment.Daily, character(*sessions).comment)
        assertEquals(CharacterComment.KeepStreak(10, 4), character(*sessions, now = evening).comment)
        assertEquals(CharacterComment.Daily, character(sessions[1], sessions[2], now = evening).comment)
    }

    @Test
    fun `첫 말은 날마다 바뀌고 빠지는 말이 없다`() {
        val lines = listOf("a", "b", "c")

        assertEquals(listOf("a", "b", "c"), rotatedByDay(lines, 3))
        assertEquals(listOf("b", "c", "a"), rotatedByDay(lines, 4))
        assertEquals(emptyList<String>(), rotatedByDay(emptyList<String>(), 4))
    }

    @Test
    fun `고르지 않으면 지금 레벨의 악기가, 고르면 그 악기가 홈에 선다`() {
        // 4레벨은 195 XP부터다.
        assertEquals(LevelIcon.TAMBOURINE, character(day(9, 195)).icon)

        val chosen = character(day(9, 195), chosen = LevelIcon.TRIANGLE)
        assertEquals(LevelIcon.TRIANGLE, chosen.icon)
        assertEquals(4, chosen.progress.level)
    }

    @Test
    fun `고른 악기를 아직 만나지 못한 레벨이 되면 지금 레벨의 악기가 선다`() {
        assertEquals(LevelIcon.TRIANGLE, character(day(9, 194), chosen = LevelIcon.TAMBOURINE).icon)
    }

    @Test
    fun `골라 둔 악기는 새 악기의 인사를 대신하지 않는다`() {
        val comment = character(day(9, 190), day(10, 5), chosen = LevelIcon.TRIANGLE).comment

        assertEquals(CharacterComment.DoneToday(5), comment)
    }

    @Test
    fun `새 악기를 만났고 홈에 다른 악기가 서 있을 때만 바꿔 세우기를 권한다`() {
        assertTrue(canOfferHome(LevelIcon.TRIANGLE, fromLevel = 3, level = 4))
        // 따라가는 중이면 저절로 바뀐다.
        assertFalse(canOfferHome(null, fromLevel = 3, level = 4))
        // 음표만 늘었다.
        assertFalse(canOfferHome(LevelIcon.TRIANGLE, fromLevel = 4, level = 5))
    }
}
