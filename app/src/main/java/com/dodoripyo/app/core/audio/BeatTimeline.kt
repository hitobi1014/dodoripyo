package com.dodoripyo.app.core.audio

import kotlin.math.floor

/**
 * 박 사이의 샘플 수를 계산한다. 타이머를 쓰지 않고 샘플 수로만 센다.
 *
 * 간격 = 샘플레이트 × 60 ÷ BPM ÷ 세분박. 정수로 내릴 때 생기는 소수점 이하는 `remainder`에 쌓아
 * 다음 박 간격에 더하므로, 오래 틀어도 박이 밀리지 않는다.
 */
class BeatTimeline(private val sampleRate: Int) {
    private var remainder = 0.0

    fun nextIntervalSamples(bpm: Int, subdivision: Int = 1): Int {
        val exact = sampleRate * 60.0 / bpm / subdivision + remainder
        val whole = floor(exact).toInt()
        remainder = exact - whole
        return whole
    }

    fun reset() {
        remainder = 0.0
    }
}
