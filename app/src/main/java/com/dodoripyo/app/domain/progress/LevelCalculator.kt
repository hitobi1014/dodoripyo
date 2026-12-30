package com.dodoripyo.app.domain.progress

import kotlin.math.sqrt

/** 레벨이 오르면 순서대로 만나는 악기. 흔한 악기에서 드문 악기로 가고 마지막은 합주다. 새 악기는 뒤에만 더한다. */
enum class LevelIcon {
    TRIANGLE,
    TAMBOURINE,
    CASTANETS,
    SNARE_DRUM,
    XYLOPHONE,
    CYMBALS,
    BASS_DRUM,
    FLUTE,
    VIOLIN,
    CLARINET,
    PIANO,
    TRUMPET,
    CELLO,
    SAXOPHONE,
    VIOLA,
    TROMBONE,
    CONTRABASS,
    HORN,
    OBOE,
    TUBA,
    TIMPANI,
    HANDBELL,
    EUPHONIUM,
    BASSOON,
    BATON,
    HARP,
    ORCHESTRA
}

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
        // 5k² + 50k가 xp를 넘지 않는 가장 큰 k. 소수 오차는 아래에서 바로잡는다.
        val half = ProgressRules.LEVEL_XP_LINEAR / (2.0 * ProgressRules.LEVEL_XP_SQUARE)
        val estimate = (sqrt(xp.toDouble() / ProgressRules.LEVEL_XP_SQUARE + half * half) - half).toInt()
        var level = ProgressRules.MIN_LEVEL + estimate
        while (levelXp(level + 1) <= xp) level++
        while (level > ProgressRules.MIN_LEVEL && levelXp(level) > xp) level--
        val start = levelXp(level)
        val next = levelXp(level + 1)
        return LevelProgress(level, xp, next, (xp - start).toFloat() / (next - start))
    }

    /** 음표가 다 쌓이면 다음 아이콘이 된다. 마지막 아이콘 뒤로는 레벨 숫자만 오른다. */
    fun icon(level: Int): LevelIcon = LevelIcon.entries[iconStep(level) / ProgressRules.NOTES_PER_ICON]

    /** 아이콘 머리 위에 쌓인 음표 수(1부터 [ProgressRules.NOTES_PER_ICON]까지). */
    fun noteCount(level: Int): Int = iconStep(level) % ProgressRules.NOTES_PER_ICON + 1

    private fun iconStep(level: Int): Int =
        (level - ProgressRules.MIN_LEVEL).coerceIn(0, LevelIcon.entries.size * ProgressRules.NOTES_PER_ICON - 1)

    private fun levelXp(level: Int): Int {
        val steps = level - ProgressRules.MIN_LEVEL
        return ProgressRules.LEVEL_XP_SQUARE * steps * steps + ProgressRules.LEVEL_XP_LINEAR * steps
    }
}
