package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.ClickSound

/** 오디오 스레드에서 버퍼를 채운다. [render]는 할당, 로그, 락을 쓰지 않는다. */
interface ClickRenderer {
    /** 더 칠 것이 없다. 이 뒤로는 무음만 채운다. */
    val isFinished: Boolean

    fun render(buffer: ShortArray)
}

/** 미리 합성한 클릭. clips[소리][세기] */
class ClickClips(sampleRate: Int) {
    private val clips = Array(ClickSound.entries.size) { sound ->
        Array(ClickLevel.entries.size) { level ->
            ClickSynth.create(ClickSound.entries[sound], ClickLevel.entries[level], sampleRate)
        }
    }

    fun get(sound: ClickSound, level: ClickLevel): ShortArray = clips[sound.ordinal][level.ordinal]
}

/** 기본 메트로놈. 한 번에 한 소리만 낸다. */
class BeatRenderer(
    private val sequencer: BeatSequencer,
    private val live: LiveMetronome,
    private val clips: ClickClips,
    private val events: BeatEventQueue
) : ClickRenderer {
    private var framesFilled = 0L
    private var untilNextClick = 0
    private var clip: ShortArray? = null
    private var clipPosition = 0

    override val isFinished: Boolean get() = sequencer.isFinished

    override fun render(buffer: ShortArray) {
        val volume = live.settings.volume
        for (i in buffer.indices) {
            if (untilNextClick <= 0 && !sequencer.isFinished) startNextClick()
            val playing = clip
            if (playing == null) {
                buffer[i] = 0
            } else {
                buffer[i] = (playing[clipPosition] * volume).toInt().toShort()
                clipPosition++
                if (clipPosition >= playing.size) clip = null
            }
            untilNextClick--
            framesFilled++
        }
    }

    private fun startNextClick() {
        val settings = live.settings
        untilNextClick = sequencer.advance(settings, live.isTrainerActive, live.sections, live.loopSections)
        if (sequencer.isFinished) return
        if (sequencer.isBeatStart) {
            events.offer(
                framesFilled,
                sequencer.beatIndex,
                sequencer.bpm,
                sequencer.isCountIn,
                sequencer.sectionIndex,
                sequencer.songBar
            )
        }
        clip = sequencer.level?.let { clips.get(settings.sound, it) }
        clipPosition = 0
    }
}
