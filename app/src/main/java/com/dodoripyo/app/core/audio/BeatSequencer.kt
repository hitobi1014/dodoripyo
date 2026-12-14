package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.BeatAccent
import com.dodoripyo.app.domain.model.MetronomeSettings

/** 클릭의 세기. 선언 순서가 [ClickSynth]가 만든 배열의 인덱스다. */
enum class ClickLevel { ACCENT, BEAT, SUBDIVISION }

/**
 * 다음 클릭이 무엇이고 그다음 클릭까지 몇 샘플인지 정한다.
 * 설정은 박이 시작할 때만 읽으므로, 재생 중에 바꾼 값은 다음 박부터 적용된다.
 * 오디오 스레드에서 부르므로 할당하지 않는다.
 */
class BeatSequencer(sampleRate: Int) {
    private val timeline = BeatTimeline(sampleRate)
    private var current = MetronomeSettings()
    private var tickInBeat = 0

    /** 지금 박 (0부터). */
    var beatIndex = -1
        private set

    /** 이번 칸의 세기. 소리를 내지 않는 칸이면 null. */
    var level: ClickLevel? = ClickLevel.BEAT
        private set

    val isBeatStart: Boolean get() = tickInBeat == 0

    /** 다음 클릭으로 넘어가고, 그 클릭부터 다음 클릭까지의 샘플 수를 돌려준다. */
    fun advance(latest: MetronomeSettings): Int {
        tickInBeat = if (beatIndex < 0) 0 else (tickInBeat + 1) % current.rhythm.split
        if (tickInBeat == 0) {
            current = latest
            beatIndex = if (beatIndex + 1 >= current.beatsPerBar) 0 else beatIndex + 1
        }
        level = currentLevel()
        return timeline.nextIntervalSamples(current.clickBpm, current.rhythm.split)
    }

    private fun currentLevel(): ClickLevel? {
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
