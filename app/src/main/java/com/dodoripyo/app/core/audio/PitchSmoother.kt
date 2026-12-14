package com.dodoripyo.app.core.audio

/**
 * 최근 주파수 [size]개의 중앙값으로 바늘 떨림을 줄인다.
 * 감지에 잠깐 실패하면 앞 값을 유지하고, [maxMisses]번 이어지면 소리가 끝난 것으로 보고 비운다.
 */
class PitchSmoother(private val size: Int = 5, private val maxMisses: Int = 6) {
    private val values = DoubleArray(size)
    private val sorted = DoubleArray(size)
    private var count = 0
    private var next = 0
    private var misses = 0

    /** [frequency]가 null이면 감지하지 못한 것이다. 보여 줄 주파수가 없으면 null. */
    fun add(frequency: Double?): Double? {
        if (frequency == null) {
            if (++misses >= maxMisses) reset()
        } else {
            misses = 0
            values[next] = frequency
            next = (next + 1) % size
            if (count < size) count++
        }
        return median()
    }

    fun reset() {
        count = 0
        next = 0
        misses = 0
    }

    private fun median(): Double? {
        if (count == 0) return null
        values.copyInto(sorted, endIndex = count)
        sorted.sort(0, count)
        return (sorted[(count - 1) / 2] + sorted[count / 2]) / 2
    }
}
