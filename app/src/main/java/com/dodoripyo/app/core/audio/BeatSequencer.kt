package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.BeatAccent
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.TempoTrainer

/** 클릭의 세기. 선언 순서가 [ClickSynth]가 만든 배열의 인덱스다. */
enum class ClickLevel { ACCENT, BEAT, SUBDIVISION }

/**
 * 다음 클릭이 무엇이고 그다음 클릭까지 몇 샘플인지 정한다.
 * 설정은 박이 시작할 때만 읽으므로, 재생 중에 바꾼 값은 다음 박부터 적용된다.
 * 오디오 스레드에서 부르므로 할당하지 않는다.
 */
class BeatSequencer(sampleRate: Int, private val countInBars: Int = 0, private val trainer: TempoTrainer? = null) {
    private val timeline = BeatTimeline(sampleRate)
    private var current = MetronomeSettings()
    private var tickInBeat = 0
    private var barsStarted = 0

    /** 지금 박의 BPM. 템포 올리기 중에는 설정값과 다를 수 있다. */
    var bpm = 0
        private set

    /** 예비 박을 치는 중. */
    val isCountIn: Boolean get() = barsStarted <= countInBars

    // 예비 박은 나눠 치지 않는다.
    private val split: Int get() = if (isCountIn) 1 else current.rhythm.split

    /** 지금 박 (0부터). */
    var beatIndex = -1
        private set

    /** 이번 칸의 세기. 소리를 내지 않는 칸이면 null. */
    var level: ClickLevel? = ClickLevel.BEAT
        private set

    val isBeatStart: Boolean get() = tickInBeat == 0

    /** 다음 클릭으로 넘어가고, 그 클릭부터 다음 클릭까지의 샘플 수를 돌려준다. */
    fun advance(latest: MetronomeSettings, useTrainer: Boolean = true): Int {
        tickInBeat = if (beatIndex < 0) 0 else (tickInBeat + 1) % split
        if (tickInBeat == 0) {
            current = latest
            beatIndex = if (beatIndex + 1 >= current.beatsPerBar) 0 else beatIndex + 1
            if (beatIndex == 0) barsStarted++
            val bars = (barsStarted - 1 - countInBars).coerceAtLeast(0)
            bpm = if (useTrainer && trainer != null) trainer.bpmAfter(bars) else current.bpm
        }
        level = currentLevel()
        return timeline.nextIntervalSamples(current.clickBpmFor(bpm), split)
    }

    private fun currentLevel(): ClickLevel? {
        if (isCountIn) return if (beatIndex == 0) ClickLevel.ACCENT else ClickLevel.BEAT
        val accent = current.accent(beatIndex)
        val rhythm = current.rhythm
        return when {
            accent == BeatAccent.MUTE || !rhythm.sounds(tickInBeat) -> null
            tickInBeat != rhythm.firstSlot -> ClickLevel.SUBDIVISION
            accent == BeatAccent.ACCENT -> ClickLevel.ACCENT
            else -> ClickLevel.BEAT
        }
    }
}
