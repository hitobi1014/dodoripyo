package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.Polyrhythm

/**
 * 두 줄의 다음 소리가 언제 나는지 정한다. 한 바퀴를 (윗줄 횟수 × 아랫줄 횟수)칸으로 나누면 두 줄의 소리가
 * 모두 정수 칸에 놓이므로, 칸으로 순서를 정하고 샘플 수는 한 흐름으로만 센다. 그래서 오래 틀어도 두 줄이
 * 서로 어긋나지 않는다. 오디오 스레드에서 부르므로 할당하지 않는다.
 *
 * 횟수는 한 바퀴가 시작할 때, BPM은 다음 소리부터 적용한다.
 */
class PolyrhythmSequencer(private val sampleRate: Int, private val countInBars: Int = 0) {
    private var upperCount = 1
    private var lowerCount = 1

    // 지금 소리가 놓인 칸. 처음에는 한 바퀴가 막 끝난 것으로 본다.
    private var tick = 1
    private var remainder = 0.0
    private var cyclesStarted = 0

    /** 이번에 치는 윗줄 칸 (0부터). 이번에 치지 않으면 [NONE]. */
    var upperHit = NONE
        private set

    /** 이번에 치는 아랫줄 칸 (0부터). 이번에 치지 않으면 [NONE]. */
    var lowerHit = NONE
        private set

    /** 예비 박을 치는 중. 아랫줄만 친다. */
    val isCountIn: Boolean get() = cyclesStarted <= countInBars

    /** 두 줄이 함께 시작하는 첫 박. */
    val isCycleStart: Boolean get() = tick == 0

    private val ticksPerCycle: Int get() = upperCount * lowerCount

    /** 다음 소리로 넘어가고, 그 소리부터 다음 소리까지의 샘플 수를 돌려준다. */
    fun advance(latest: Polyrhythm): Int {
        tick = if (cyclesStarted == 0) ticksPerCycle else nextTick()
        if (tick >= ticksPerCycle) {
            tick = 0
            cyclesStarted++
            upperCount = latest.upper.count
            lowerCount = latest.lower.count
        }
        // 윗줄은 lowerCount칸마다, 아랫줄은 upperCount칸마다 친다.
        upperHit = if (!isCountIn && tick % lowerCount == 0) tick / lowerCount else NONE
        lowerHit = if (tick % upperCount == 0) tick / upperCount else NONE
        // 아랫줄 한 번(60 ÷ BPM초)이 upperCount칸이다.
        val samplesPerTick = sampleRate * 60.0 / latest.bpm / upperCount
        val exact = (nextTick() - tick) * samplesPerTick + remainder
        val whole = exact.toInt()
        remainder = exact - whole
        return whole
    }

    private fun nextTick(): Int {
        val nextLower = (tick / upperCount + 1) * upperCount
        if (isCountIn) return nextLower
        val nextUpper = (tick / lowerCount + 1) * lowerCount
        return minOf(nextLower, nextUpper)
    }

    companion object {
        const val NONE = -1
    }
}
