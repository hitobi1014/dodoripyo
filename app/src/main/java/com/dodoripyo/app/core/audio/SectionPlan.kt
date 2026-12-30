package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.TempoSection
import com.dodoripyo.app.domain.model.startBar

/**
 * 오디오 스레드가 할당 없이 읽게 구간을 배열로 풀어 둔 것. [startIndex]번째 구간부터 친다.
 * 재생 중에 새 객체로 바꾸면 다음 마디부터 그 객체의 처음으로 옮겨 간다.
 */
class SectionPlan(sections: List<TempoSection>, startIndex: Int = 0) {
    private val barCounts = IntArray(sections.size) { sections[it].bars }
    private val bpms = IntArray(sections.size) { sections[it].bpm }
    private val rhythms = Array(sections.size) { sections[it].rhythm }
    private val firstBars = IntArray(sections.size) { sections.startBar(it) }

    val size: Int get() = barCounts.size
    val startIndex = startIndex.coerceIn(0, (sections.size - 1).coerceAtLeast(0))

    init {
        require(sections.isNotEmpty())
    }

    fun bars(index: Int): Int = barCounts[index]

    fun bpm(index: Int): Int = bpms[index]

    fun rhythm(index: Int): Rhythm = rhythms[index]

    /** 구간이 시작하는 마디 번호(1부터). */
    fun firstBar(index: Int): Int = firstBars[index]
}
