package com.dodoripyo.app.domain.progress

enum class AchievementType { FIRST_SESSION, STREAK_7, STREAK_30, TOTAL_10H, TOTAL_100H, SONG_TARGET_BPM }

/** 업적 하나. [refId]는 곡 업적일 때의 곡 id다. */
data class Achievement(val type: AchievementType, val refId: String? = null)

/** 업적을 판단할 때 보는 값. 저장한 뒤의 전체 기록에서 만든다. */
data class AchievementStats(
    val sessionCount: Int = 0,
    val totalSeconds: Long = 0,
    val streakDays: Int = 0,
    /** 목표 BPM 이상으로 끝낸 세트가 있는 곡. */
    val reachedSongIds: Set<String> = emptySet()
)

object AchievementChecker {
    /** 조건을 채운 업적 중 [earned]에 없는 것. */
    fun newAchievements(stats: AchievementStats, earned: Set<Achievement>): List<Achievement> {
        val hour = ProgressRules.SECONDS_PER_HOUR
        val reached = listOfNotNull(
            AchievementType.FIRST_SESSION.takeIf { stats.sessionCount >= 1 },
            AchievementType.STREAK_7.takeIf { stats.streakDays >= ProgressRules.SHORT_STREAK_DAYS },
            AchievementType.STREAK_30.takeIf { stats.streakDays >= ProgressRules.LONG_STREAK_DAYS },
            AchievementType.TOTAL_10H.takeIf { stats.totalSeconds >= ProgressRules.SHORT_TOTAL_HOURS * hour },
            AchievementType.TOTAL_100H.takeIf { stats.totalSeconds >= ProgressRules.LONG_TOTAL_HOURS * hour }
        ).map { Achievement(it) }
        val songs = stats.reachedSongIds.sorted().map { Achievement(AchievementType.SONG_TARGET_BPM, it) }
        return (reached + songs).filterNot { it in earned }
    }
}
