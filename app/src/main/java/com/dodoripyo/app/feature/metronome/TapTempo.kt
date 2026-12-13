package com.dodoripyo.app.feature.metronome

import kotlin.math.roundToInt

/** 최근 4번 탭의 평균 간격으로 BPM을 계산한다. 오래 쉬었다가 누르면 새로 센다. */
class TapTempo {
    private val taps = ArrayDeque<Long>()

    /** @return 탭이 두 번 이상 모였으면 BPM, 아니면 null. 범위 제한은 하지 않는다. */
    fun tap(timeMillis: Long): Int? {
        val last = taps.lastOrNull()
        if (last != null && timeMillis - last > RESET_AFTER_MS) taps.clear()
        taps.addLast(timeMillis)
        if (taps.size > MAX_TAPS) taps.removeFirst()
        val span = taps.last() - taps.first()
        if (taps.size < 2 || span <= 0) return null
        return (60_000.0 * (taps.size - 1) / span).roundToInt()
    }

    private companion object {
        const val MAX_TAPS = 4

        // 가장 느린 20 BPM의 간격(3초)보다 조금 길게 잡는다.
        const val RESET_AFTER_MS = 3_200L
    }
}
