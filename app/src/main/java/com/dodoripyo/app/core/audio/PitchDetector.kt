package com.dodoripyo.app.core.audio

import kotlin.math.sqrt

/** 감지한 음높이. [confidence]는 0~1이고 클수록 또렷한 주기 신호다. */
data class Pitch(val frequency: Double, val confidence: Double)

/**
 * YIN 알고리즘으로 음높이를 구한다 (D3).
 * 계산용 배열을 다시 쓰므로 한 스레드에서만 호출한다.
 */
class PitchDetector {
    private val difference = DoubleArray(BUFFER_SIZE / 2 + 1)
    private val normalized = DoubleArray(BUFFER_SIZE / 2 + 1)

    /** [samples]의 앞 [BUFFER_SIZE]개(-1~1)를 본다. 소리가 작거나 주기가 또렷하지 않으면 null. */
    fun detect(samples: FloatArray, sampleRate: Int): Pitch? {
        require(samples.size >= BUFFER_SIZE) { "samples must have at least $BUFFER_SIZE values" }
        if (rms(samples) < MIN_RMS) return null

        // 가장 낮은 음의 주기까지만 살핀다. 배열 끝 한 칸은 보간에 쓴다.
        val maxLag = minOf(sampleRate / MIN_FREQUENCY, BUFFER_SIZE / 2)
        fillDifference(samples, maxLag)
        val lag = findPeriod(maxLag)
        val confidence = 1.0 - normalized[lag]
        if (confidence < MIN_CONFIDENCE) return null

        val frequency = sampleRate / interpolate(lag, maxLag)
        return if (frequency in MIN_FREQUENCY.toDouble()..MAX_FREQUENCY) Pitch(frequency, confidence) else null
    }

    private fun rms(samples: FloatArray): Double {
        var sum = 0.0
        for (i in 0 until BUFFER_SIZE) sum += samples[i].toDouble() * samples[i]
        return sqrt(sum / BUFFER_SIZE)
    }

    // 차이 함수와 누적 평균 정규화(YIN 2, 3단계).
    private fun fillDifference(samples: FloatArray, maxLag: Int) {
        val window = BUFFER_SIZE - maxLag
        normalized[0] = 1.0
        var runningSum = 0.0
        for (lag in 1..maxLag) {
            var sum = 0.0
            for (i in 0 until window) {
                val delta = (samples[i] - samples[i + lag]).toDouble()
                sum += delta * delta
            }
            difference[lag] = sum
            runningSum += sum
            normalized[lag] = if (runningSum > 0.0) sum * lag / runningSum else 1.0
        }
    }

    // 문턱 아래로 처음 내려간 골짜기의 바닥. 없으면 전체에서 가장 낮은 곳이다.
    private fun findPeriod(maxLag: Int): Int {
        var best = 2
        for (lag in 2 until maxLag) {
            if (normalized[lag] < DIP_THRESHOLD) {
                var bottom = lag
                while (bottom + 1 < maxLag && normalized[bottom + 1] < normalized[bottom]) bottom++
                return bottom
            }
            if (normalized[lag] < normalized[best]) best = lag
        }
        return best
    }

    // 세 점을 지나는 포물선의 꼭짓점으로 샘플 사이의 주기를 구한다. 정규화 전 값이 덜 치우친다.
    private fun interpolate(lag: Int, maxLag: Int): Double {
        if (lag < 2 || lag >= maxLag) return lag.toDouble()
        val before = difference[lag - 1]
        val after = difference[lag + 1]
        val curve = before - 2 * difference[lag] + after
        if (curve <= 0.0) return lag.toDouble()
        return lag + ((before - after) / (2 * curve)).coerceIn(-1.0, 1.0)
    }

    companion object {
        const val BUFFER_SIZE = 4096

        /** 이보다 작은 소리(RMS)는 계산하지 않는다. */
        const val MIN_RMS = 0.01

        const val MIN_CONFIDENCE = 0.8
        private const val DIP_THRESHOLD = 0.1
        private const val MIN_FREQUENCY = 50
        private const val MAX_FREQUENCY = 2500.0
    }
}
