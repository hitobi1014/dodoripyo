package com.dodoripyo.app.domain.progress

import kotlin.math.sqrt

enum class Title { BEGINNER, STUDENT, PERFORMER, SKILLED, MAESTRO }

data class LevelProgress(
    val level: Int,
    val xp: Int,
    /** 다음 레벨이 되는 누적 XP. */
    val nextLevelXp: Int,
    /** 지금 레벨 구간에서 채운 비율(0 이상 1 미만). */
    val fraction: Float
) {
    val remainingXp: Int get() = nextLevelXp - xp
}

object LevelCalculator {
    fun progress(xp: Int): LevelProgress {
        val level = sqrt(xp.toDouble() / ProgressRules.LEVEL_XP_FACTOR).toInt()
            .coerceAtLeast(ProgressRules.MIN_LEVEL)
        // 첫 레벨은 0 XP부터다.
        val start = if (level == ProgressRules.MIN_LEVEL) 0 else levelXp(level)
        val next = levelXp(level + 1)
        return LevelProgress(level, xp, next, (xp - start).toFloat() / (next - start))
    }

    fun title(level: Int): Title = when {
        level >= ProgressRules.MAESTRO_LEVEL -> Title.MAESTRO
        level >= ProgressRules.SKILLED_LEVEL -> Title.SKILLED
        level >= ProgressRules.PERFORMER_LEVEL -> Title.PERFORMER
        level >= ProgressRules.STUDENT_LEVEL -> Title.STUDENT
        else -> Title.BEGINNER
    }

    private fun levelXp(level: Int): Int = ProgressRules.LEVEL_XP_FACTOR * level * level
}
