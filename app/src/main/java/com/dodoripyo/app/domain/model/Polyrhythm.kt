package com.dodoripyo.app.domain.model

import kotlin.math.roundToInt

/** 폴리리듬의 한 줄. 한 바퀴를 [count]번으로 똑같이 나눠 친다. */
data class PolyrhythmLine(
    val count: Int,
    val sound: ClickSound,
    val volume: Float = 1f,
    /** 끄면 소리만 나지 않고 박은 그대로 흐른다. */
    val isOn: Boolean = true
) {
    fun coerced() = copy(count = count.coerceIn(COUNT_RANGE), volume = volume.coerceIn(0f, 1f))

    companion object {
        val COUNT_RANGE = 1..9
    }
}

/** 두 줄이 같은 시간을 다른 개수로 나누는 리듬. [bpm]은 아랫줄이 1분에 치는 횟수다. */
data class Polyrhythm(
    /** 메트로놈 탭에서 폴리리듬을 골라 두었는지. */
    val isSelected: Boolean = false,
    val bpm: Int = 60,
    val upper: PolyrhythmLine = PolyrhythmLine(count = 3, sound = ClickSound.CLICK),
    val lower: PolyrhythmLine = PolyrhythmLine(count = 2, sound = ClickSound.WOOD)
) {
    /** 윗줄이 1분에 치는 횟수. 나누어떨어지지 않으면 반올림한다. */
    val upperBpm: Int get() = (bpm.toDouble() * upper.count / lower.count).roundToInt()

    fun withCounts(upperCount: Int, lowerCount: Int) =
        copy(upper = upper.copy(count = upperCount), lower = lower.copy(count = lowerCount)).coerced()

    fun coerced() = copy(
        bpm = bpm.coerceIn(MetronomeSettings.MIN_BPM, MetronomeSettings.MAX_BPM),
        upper = upper.coerced(),
        lower = lower.coerced()
    )

    companion object {
        /** 자주 쓰는 비율 (윗줄, 아랫줄). */
        val COMMON_RATIOS = listOf(3 to 2, 4 to 3, 5 to 4, 2 to 3)
    }
}
