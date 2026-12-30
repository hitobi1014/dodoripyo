package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.BeatAccent
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.TempoTrainer

/** 클릭의 세기. 선언 순서가 [ClickSynth]가 만든 배열의 인덱스다. */
enum class ClickLevel { ACCENT, BEAT, SUBDIVISION }

/**
 * 다음 클릭이 무엇이고 그다음 클릭까지 몇 샘플인지 정한다.
 * 설정은 박이 시작할 때만 읽으므로, 재생 중에 바꾼 값은 다음 박부터 적용된다.
 * 구간은 마디 첫 박에서만 넘긴다. 오디오 스레드에서 부르므로 할당하지 않는다.
 */
class BeatSequencer(sampleRate: Int, private val countInBars: Int = 0, private val trainer: TempoTrainer? = null) {
    private val timeline = BeatTimeline(sampleRate)
    private var current = MetronomeSettings()
    private var tickInBeat = 0
    private var barsStarted = 0

    private var plan: SectionPlan? = null
    private var barInSection = 0

    /** 지금 박의 BPM. 구간 재생이나 템포 올리기 중에는 설정값과 다를 수 있다. */
    var bpm = 0
        private set

    /** 지금 구간 (0부터). 구간 재생이 아니면 [BeatEventQueue.NONE]. */
    var sectionIndex = BeatEventQueue.NONE
        private set

    /** 곡 전체에서 몇 번째 마디인지 (1부터). 구간 재생이 아니면 0. */
    val songBar: Int get() = plan?.let { it.firstBar(sectionIndex) + barInSection } ?: 0

    /** 반복하지 않는 구간 재생이 마지막 마디까지 끝났다. */
    var isFinished = false
        private set

    /** 예비 박을 치는 중. */
    val isCountIn: Boolean get() = barsStarted <= countInBars

    private val rhythm: Rhythm get() = plan?.rhythm(sectionIndex) ?: current.rhythm

    // 예비 박은 나눠 치지 않는다.
    private val split: Int get() = if (isCountIn) 1 else rhythm.split

    /** 지금 박 (0부터). */
    var beatIndex = -1
        private set

    /** 이번 칸의 세기. 소리를 내지 않는 칸이면 null. */
    var level: ClickLevel? = ClickLevel.BEAT
        private set

    val isBeatStart: Boolean get() = tickInBeat == 0

    /** 다음 클릭으로 넘어가고, 그 클릭부터 다음 클릭까지의 샘플 수를 돌려준다. */
    fun advance(
        latest: MetronomeSettings,
        useTrainer: Boolean = true,
        sections: SectionPlan? = null,
        loopSections: Boolean = true
    ): Int {
        tickInBeat = if (beatIndex < 0) 0 else (tickInBeat + 1) % split
        if (tickInBeat == 0) {
            current = latest
            beatIndex = if (beatIndex + 1 >= current.beatsPerBar) 0 else beatIndex + 1
            if (sections == null) clearSections()
            if (beatIndex == 0) {
                barsStarted++
                if (sections != null) startSectionBar(sections, loopSections)
            }
            bpm = currentBpm(useTrainer)
        }
        level = if (isFinished) null else currentLevel()
        return timeline.nextIntervalSamples(current.clickBpmFor(bpm), split)
    }

    private fun clearSections() {
        plan = null
        sectionIndex = BeatEventQueue.NONE
        barInSection = 0
    }

    private fun startSectionBar(latest: SectionPlan, loop: Boolean) {
        if (latest !== plan) {
            plan = latest
            sectionIndex = latest.startIndex
            barInSection = 0
            return
        }
        // 예비 박과 그 뒤의 첫 마디는 시작할 구간에 머문다.
        if (barsStarted <= countInBars + 1) return
        barInSection++
        if (barInSection < latest.bars(sectionIndex)) return
        when {
            sectionIndex + 1 < latest.size -> {
                sectionIndex++
                barInSection = 0
            }

            loop -> {
                sectionIndex = 0
                barInSection = 0
            }

            else -> isFinished = true
        }
    }

    private fun currentBpm(useTrainer: Boolean): Int {
        plan?.let { return it.bpm(sectionIndex) }
        val bars = (barsStarted - 1 - countInBars).coerceAtLeast(0)
        return if (useTrainer && trainer != null) trainer.bpmAfter(bars) else current.bpm
    }

    private fun currentLevel(): ClickLevel? {
        if (isCountIn) return if (beatIndex == 0) ClickLevel.ACCENT else ClickLevel.BEAT
        val accent = current.accent(beatIndex)
        val rhythm = rhythm
        return when {
            accent == BeatAccent.MUTE || !rhythm.sounds(tickInBeat) -> null
            tickInBeat != rhythm.firstSlot -> ClickLevel.SUBDIVISION
            accent == BeatAccent.ACCENT -> ClickLevel.ACCENT
            else -> ClickLevel.BEAT
        }
    }
}
