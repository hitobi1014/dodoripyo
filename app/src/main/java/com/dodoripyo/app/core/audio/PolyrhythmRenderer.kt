package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.PolyrhythmLine

/** 폴리리듬. 두 줄의 소리를 섞고, 겹쳐서 커진 부분은 찢어지지 않게 눌러 준다. */
class PolyrhythmRenderer(
    private val sequencer: PolyrhythmSequencer,
    private val live: LiveMetronome,
    private val clips: ClickClips,
    private val events: BeatEventQueue
) : ClickRenderer {
    private var framesFilled = 0L
    private var untilNextClick = 0

    private var upperClip: ShortArray? = null
    private var upperPosition = 0
    private var upperSlot = PolyrhythmSequencer.NONE
    private var lowerClip: ShortArray? = null
    private var lowerPosition = 0
    private var lowerSlot = PolyrhythmSequencer.NONE

    override val isFinished: Boolean get() = false

    override fun render(buffer: ShortArray) {
        val volumes = live.polyrhythm
        val upperVolume = volumes.upper.volume
        val lowerVolume = volumes.lower.volume
        for (i in buffer.indices) {
            if (untilNextClick <= 0) startNextClick()
            var mixed = 0f
            upperClip?.let {
                mixed += it[upperPosition++] * upperVolume
                if (upperPosition >= it.size) upperClip = null
            }
            lowerClip?.let {
                mixed += it[lowerPosition++] * lowerVolume
                if (lowerPosition >= it.size) lowerClip = null
            }
            buffer[i] = limit(mixed).toInt().toShort()
            untilNextClick--
            framesFilled++
        }
    }

    private fun startNextClick() {
        val rhythm = live.polyrhythm
        untilNextClick = sequencer.advance(rhythm)
        val level = if (sequencer.isCycleStart) ClickLevel.ACCENT else ClickLevel.BEAT
        if (sequencer.upperHit != PolyrhythmSequencer.NONE) {
            upperSlot = sequencer.upperHit
            upperClip = clipOf(rhythm.upper, level)
            upperPosition = 0
        }
        if (sequencer.lowerHit != PolyrhythmSequencer.NONE) {
            lowerSlot = sequencer.lowerHit
            // 예비 박은 아랫줄을 꺼 두었어도 들려준다.
            lowerClip = if (sequencer.isCountIn) clips.get(rhythm.lower.sound, level) else clipOf(rhythm.lower, level)
            lowerPosition = 0
        }
        events.offer(framesFilled, lowerSlot, rhythm.bpm, sequencer.isCountIn, upperBeat = upperSlot)
    }

    private fun clipOf(line: PolyrhythmLine, level: ClickLevel): ShortArray? =
        if (line.isOn) clips.get(line.sound, level) else null

    companion object {
        private const val MAX = Short.MAX_VALUE.toFloat()
        private const val KNEE = 0.7f * MAX
        private const val ROOM = MAX - KNEE

        /** [KNEE]까지는 그대로 두고, 넘는 만큼만 부드럽게 눌러 [MAX] 아래에 둔다. */
        fun limit(sample: Float): Float {
            val size = if (sample < 0) -sample else sample
            if (size <= KNEE) return sample
            val over = (size - KNEE) / ROOM
            val limited = KNEE + ROOM * over / (1 + over)
            return if (sample < 0) -limited else limited
        }
    }
}
