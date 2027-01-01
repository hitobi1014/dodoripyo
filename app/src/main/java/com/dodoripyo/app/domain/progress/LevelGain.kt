package com.dodoripyo.app.domain.progress

/** 연습 하나로 레벨이 어디에서 어디까지 갔는지. */
data class LevelGain(val before: LevelProgress, val after: LevelProgress) {
    val isLevelUp: Boolean get() = after.level > before.level

    /** 레벨이 오르면 끝까지 찬 뒤 0에서 다시 찬다. [progress]가 0이면 연습 전, 1이면 연습 뒤의 막대다. */
    fun at(progress: Float): LevelBar {
        if (progress <= 0f) return LevelBar(before.level, before.fraction)
        if (progress >= 1f) return LevelBar(after.level, after.fraction)
        val distance = (after.level - before.level) + after.fraction - before.fraction
        val filled = before.fraction + distance * progress
        val levels = filled.toInt()
        return LevelBar(before.level + levels, filled - levels)
    }

    companion object {
        fun of(beforeXp: Int, afterXp: Int) =
            LevelGain(LevelCalculator.progress(beforeXp), LevelCalculator.progress(afterXp))
    }
}

/** 레벨 막대의 한 순간. */
data class LevelBar(val level: Int, val fraction: Float)
