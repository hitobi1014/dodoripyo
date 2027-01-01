package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.ClickSound

/** 오디오 스레드에서 버퍼를 채운다. [render]는 할당, 로그, 락을 쓰지 않는다. */
interface ClickRenderer {
    /** 더 칠 것이 없다. 이 뒤로는 무음만 채운다. */
    val isFinished: Boolean

    fun render(buffer: ShortArray)
}

/** 미리 합성한 클릭. clips[소리][세기] */
class ClickClips(val sampleRate: Int) {
    private val clips = Array(ClickSound.entries.size) { sound ->
        Array(ClickLevel.entries.size) { level ->
            ClickSynth.create(ClickSound.entries[sound], ClickLevel.entries[level], sampleRate)
        }
    }

    fun get(sound: ClickSound, level: ClickLevel): ShortArray = clips[sound.ordinal][level.ordinal]
}

/**
 * 한 줄의 소리. 앞 소리가 울리는 중에 다음 소리가 오면 앞 소리를 짧게 줄여 뚝 끊기는 잡음을 막는다.
 * 오디오 스레드에서 부르므로 할당하지 않는다.
 */
class ClickVoice {
    private var clip: ShortArray? = null
    private var position = 0
    private var tail: ShortArray? = null
    private var tailPosition = 0
    private var tailLeft = 0

    fun start(next: ShortArray) {
        tail = clip
        tailPosition = position
        tailLeft = TAIL_FRAMES
        clip = next
        position = 0
    }

    fun stop() {
        clip = null
        tail = null
    }

    fun next(): Int {
        var sample = 0
        clip?.let {
            sample += it[position++]
            if (position >= it.size) clip = null
        }
        tail?.let {
            sample += it[tailPosition++] * tailLeft / TAIL_FRAMES
            tailLeft--
            if (tailLeft == 0 || tailPosition >= it.size) tail = null
        }
        return sample.coerceIn(-Short.MAX_VALUE.toInt(), Short.MAX_VALUE.toInt())
    }

    private companion object {
        /** 48kHz에서 약 3ms. */
        const val TAIL_FRAMES = 144
    }
}

/** 기본 메트로놈. 새 소리는 울리던 소리를 끊고 난다. 소리 없는 칸에서는 앞 소리의 여운이 이어진다. */
class BeatRenderer(
    private val sequencer: BeatSequencer,
    private val live: LiveMetronome,
    private val clips: ClickClips,
    private val events: BeatEventQueue,
    /** 소리가 난 때. 박 사이의 분할도 담고, 소리 없는 박은 담지 않는다. */
    private val clicks: BeatEventQueue = BeatEventQueue()
) : ClickRenderer {
    private var framesFilled = 0L
    private var untilNextClick = 0
    private val voice = ClickVoice()

    override val isFinished: Boolean get() = sequencer.isFinished

    override fun render(buffer: ShortArray) {
        val volume = live.settings.volume
        for (i in buffer.indices) {
            if (untilNextClick <= 0 && !sequencer.isFinished) startNextClick()
            buffer[i] = (voice.next() * volume).toInt().toShort()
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
        sequencer.level?.let {
            voice.start(clips.get(settings.sound, it))
            clicks.offer(framesFilled, sequencer.beatIndex)
        }
    }
}
