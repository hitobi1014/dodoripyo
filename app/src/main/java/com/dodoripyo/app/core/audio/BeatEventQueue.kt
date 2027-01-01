package com.dodoripyo.app.core.audio

import java.util.concurrent.atomic.AtomicLong

/**
 * 오디오 스레드(쓰기 하나)가 "몇 번째 프레임에서 몇 번째 박이 시작하는지"를 남기고,
 * 화면 동기화 스레드(읽기 하나)가 실제 재생 위치로 지금 들리는 박을 찾는다. 락도 할당도 없다.
 */
class BeatEventQueue(private val capacity: Int = 64) {
    private val frames = LongArray(capacity)
    private val beats = IntArray(capacity)
    private val bpms = IntArray(capacity)
    private val countIns = BooleanArray(capacity)
    private val sections = IntArray(capacity)
    private val songBars = IntArray(capacity)
    private val upperBeats = IntArray(capacity)
    private val written = AtomicLong()

    // 읽기 스레드 전용
    private var read = 0L
    private var audibleBeat = NONE

    /** 지금까지 들린 박의 수. 한 마디가 한 박이면 [beatAt]의 값이 그대로여서 새 박인지는 이것으로 안다. */
    val audibleCount: Long get() = read

    /** 마지막으로 [beatAt]이 돌려준 박의 BPM. */
    var audibleBpm = 0
        private set
    var isAudibleCountIn = false
        private set

    /** 들리는 구간. 구간 재생이 아니면 [NONE]. */
    var audibleSection = NONE
        private set
    var audibleSongBar = 0
        private set

    /** 폴리리듬 윗줄의 칸. 아랫줄은 [beatAt]이 돌려준다. */
    var audibleUpperBeat = NONE
        private set

    fun offer(
        frame: Long,
        beat: Int,
        bpm: Int = 0,
        isCountIn: Boolean = false,
        section: Int = NONE,
        songBar: Int = 0,
        upperBeat: Int = NONE
    ) {
        val index = written.get()
        val slot = (index % capacity).toInt()
        frames[slot] = frame
        beats[slot] = beat
        bpms[slot] = bpm
        countIns[slot] = isCountIn
        sections[slot] = section
        songBars[slot] = songBar
        upperBeats[slot] = upperBeat
        written.set(index + 1)
    }

    /** [playedFrames]까지 재생됐을 때 들리고 있는 박. 아직 없으면 [NONE]. */
    fun beatAt(playedFrames: Long): Int {
        val end = written.get()
        // 너무 밀렸으면 덮어쓴 칸은 건너뛴다.
        if (end - read > capacity) read = end - capacity
        while (read < end && frames[(read % capacity).toInt()] <= playedFrames) {
            val slot = (read % capacity).toInt()
            audibleBeat = beats[slot]
            audibleBpm = bpms[slot]
            isAudibleCountIn = countIns[slot]
            audibleSection = sections[slot]
            audibleSongBar = songBars[slot]
            audibleUpperBeat = upperBeats[slot]
            read++
        }
        return audibleBeat
    }

    companion object {
        const val NONE = -1
    }
}
