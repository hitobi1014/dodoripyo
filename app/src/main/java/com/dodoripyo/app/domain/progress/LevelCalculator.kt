package com.dodoripyo.app.domain.progress

import kotlin.math.sqrt

/** 악기군. 내 오케스트라에서 보여 주는 순서다. */
enum class InstrumentFamily { PERCUSSION, BRASS, WOODWIND, STRINGS, KEYBOARD_AND_BATON }

/** 레벨이 오르면 순서대로 만나는 악기. 흔한 악기에서 드문 악기로 가고 마지막은 합주다. 새 악기는 뒤에만 더한다. */
enum class LevelIcon(
    /** 내 오케스트라에서 앉는 자리. 합주는 자리가 없다. */
    val family: InstrumentFamily?
) {
    TRIANGLE(InstrumentFamily.PERCUSSION),
    TAMBOURINE(InstrumentFamily.PERCUSSION),
    CASTANETS(InstrumentFamily.PERCUSSION),
    SNARE_DRUM(InstrumentFamily.PERCUSSION),
    XYLOPHONE(InstrumentFamily.PERCUSSION),
    CYMBALS(InstrumentFamily.PERCUSSION),
    BASS_DRUM(InstrumentFamily.PERCUSSION),
    FLUTE(InstrumentFamily.WOODWIND),
    VIOLIN(InstrumentFamily.STRINGS),
    CLARINET(InstrumentFamily.WOODWIND),
    PIANO(InstrumentFamily.KEYBOARD_AND_BATON),
    TRUMPET(InstrumentFamily.BRASS),
    CELLO(InstrumentFamily.STRINGS),
    SAXOPHONE(InstrumentFamily.WOODWIND),
    VIOLA(InstrumentFamily.STRINGS),
    TROMBONE(InstrumentFamily.BRASS),
    CONTRABASS(InstrumentFamily.STRINGS),
    HORN(InstrumentFamily.BRASS),
    OBOE(InstrumentFamily.WOODWIND),
    TUBA(InstrumentFamily.BRASS),
    TIMPANI(InstrumentFamily.PERCUSSION),
    HANDBELL(InstrumentFamily.PERCUSSION),
    EUPHONIUM(InstrumentFamily.BRASS),
    BASSOON(InstrumentFamily.WOODWIND),
    BATON(InstrumentFamily.KEYBOARD_AND_BATON),
    HARP(InstrumentFamily.STRINGS),
    ORCHESTRA(null)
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

    /** 그 아이콘을 처음 만나는 레벨. */
    fun firstLevel(icon: LevelIcon): Int = ProgressRules.MIN_LEVEL + icon.ordinal * ProgressRules.NOTES_PER_ICON

    /** 아이콘 머리 위에 쌓인 음표 수(1부터 [ProgressRules.NOTES_PER_ICON]까지). */
    fun noteCount(level: Int): Int = iconStep(level) % ProgressRules.NOTES_PER_ICON + 1

    private fun iconStep(level: Int): Int =
        (level - ProgressRules.MIN_LEVEL).coerceIn(0, LevelIcon.entries.size * ProgressRules.NOTES_PER_ICON - 1)

    private fun levelXp(level: Int): Int {
        val steps = level - ProgressRules.MIN_LEVEL
        return ProgressRules.LEVEL_XP_SQUARE * steps * steps + ProgressRules.LEVEL_XP_LINEAR * steps
    }
}
