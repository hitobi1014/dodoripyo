package com.dodoripyo.app.domain.progress

import com.dodoripyo.app.domain.progress.AchievementType.FIRST_SESSION
import com.dodoripyo.app.domain.progress.AchievementType.SONG_TARGET_BPM
import com.dodoripyo.app.domain.progress.AchievementType.STREAK_30
import com.dodoripyo.app.domain.progress.AchievementType.STREAK_7
import com.dodoripyo.app.domain.progress.AchievementType.TOTAL_100H
import com.dodoripyo.app.domain.progress.AchievementType.TOTAL_10H
import org.junit.Assert.assertEquals
import org.junit.Test

class AchievementCheckerTest {
    private fun types(stats: AchievementStats, earned: Set<Achievement> = emptySet()) =
        AchievementChecker.newAchievements(stats, earned).map { it.type }

    @Test
    fun `기록이 없으면 아무것도 주지 않는다`() {
        assertEquals(emptyList<AchievementType>(), types(AchievementStats()))
    }

    @Test
    fun `첫 연습 업적은 한 번만 준다`() {
        val stats = AchievementStats(sessionCount = 1)

        assertEquals(listOf(FIRST_SESSION), types(stats))
        assertEquals(emptyList<AchievementType>(), types(stats, setOf(Achievement(FIRST_SESSION))))
    }

    @Test
    fun `연속일 경계`() {
        assertEquals(emptyList<AchievementType>(), types(AchievementStats(streakDays = 6)))
        assertEquals(listOf(STREAK_7), types(AchievementStats(streakDays = 7)))
        assertEquals(listOf(STREAK_7), types(AchievementStats(streakDays = 29)))
        assertEquals(listOf(STREAK_7, STREAK_30), types(AchievementStats(streakDays = 30)))
    }

    @Test
    fun `누적 시간 경계`() {
        assertEquals(emptyList<AchievementType>(), types(AchievementStats(totalSeconds = 35_999)))
        assertEquals(listOf(TOTAL_10H), types(AchievementStats(totalSeconds = 36_000)))
        assertEquals(listOf(TOTAL_10H), types(AchievementStats(totalSeconds = 359_999)))
        assertEquals(listOf(TOTAL_10H, TOTAL_100H), types(AchievementStats(totalSeconds = 360_000)))
    }

    @Test
    fun `곡 업적은 곡마다 한 번이다`() {
        val stats = AchievementStats(reachedSongIds = setOf("a", "b"))

        assertEquals(
            listOf(Achievement(SONG_TARGET_BPM, "b")),
            AchievementChecker.newAchievements(stats, setOf(Achievement(SONG_TARGET_BPM, "a")))
        )
    }
}
