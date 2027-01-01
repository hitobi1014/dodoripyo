package com.dodoripyo.app.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Process
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PracticeAids
import com.dodoripyo.app.domain.model.SectionPlayback
import com.dodoripyo.app.domain.model.SectionPosition
import com.dodoripyo.app.domain.model.TempoSection
import com.dodoripyo.app.domain.model.TempoTrainer
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MetronomeEngineState(
    val isPlaying: Boolean = false,
    val settings: MetronomeSettings = MetronomeSettings(),
    val isCountIn: Boolean = false,
    /** 곡의 구간. 구간 재생 중에도 [settings]의 BPM은 1구간의 BPM 그대로다. */
    val sections: SectionPlayback = SectionPlayback(),
    /** 폴리리듬 설정. 기본 메트로놈의 [settings]와 섞이지 않는다. */
    val polyrhythm: Polyrhythm = Polyrhythm(),
    /** 지금 울리는 것이 폴리리듬인지. */
    val isPolyrhythmPlaying: Boolean = false
)

/**
 * AudioTrack 스트리밍 모드로 클릭을 직접 합성해 재생하는 메트로놈 엔진.
 * 전용 오디오 스레드가 PCM 버퍼를 채우고, 박 위치는 샘플 수([BeatTimeline])로만 정한다.
 * 다른 앱 소리와 함께 재생하므로 오디오 포커스는 요청하지 않는다(D7).
 */
@Singleton
class MetronomeEngine @Inject constructor() {
    private val _state = MutableStateFlow(MetronomeEngineState())
    val state: StateFlow<MetronomeEngineState> = _state.asStateFlow()

    private val _currentBeat = MutableStateFlow<Int?>(null)

    /** 지금 스피커에서 들리는 박(0부터). 정지 중에는 null. 구독자가 있을 때만 촘촘히 갱신한다. */
    val currentBeat: StateFlow<Int?> = _currentBeat.asStateFlow()

    private val _currentUpperBeat = MutableStateFlow<Int?>(null)

    /** 폴리리듬 윗줄에서 들리는 칸(0부터). 아랫줄은 [currentBeat]다. */
    val currentUpperBeat: StateFlow<Int?> = _currentUpperBeat.asStateFlow()

    private val _beatCount = MutableStateFlow(0L)

    /** 이번 재생에서 들린 박의 순번. [currentBeat]가 같은 값이어도 새 박마다 바뀐다. */
    val beatCount: StateFlow<Long> = _beatCount.asStateFlow()

    private val _clickCount = MutableStateFlow(0L)

    /** 실제로 들린 클릭의 수. 분할도 센다. 튜너가 클릭 소리를 거를 때 쓴다. */
    val clickCount: StateFlow<Long> = _clickCount.asStateFlow()

    private val live = LiveMetronome()

    // 화면 동기화 스레드가 BPM을 올릴 때도 쓴다. start/stop의 락을 함께 쓰면 정지할 때 서로 기다린다.
    private val settingsLock = Any()

    private var countInBars = 0
    private var trainer: TempoTrainer? = null
    private var isPolyrhythmPrepared = false

    private var session: AtomicBoolean? = null
    private var thread: Thread? = null

    // 소리가 많아 합성에 시간이 걸린다. 처음 재생할 때 만든 것을 계속 쓴다.
    @Volatile
    private var cachedClips: ClickClips? = null

    /** 다음 [start] 한 번에만 쓰는 예비 박과 템포 올리기. [isPolyrhythm]이면 폴리리듬으로 친다. */
    @Synchronized
    fun prepare(aids: PracticeAids, isPolyrhythm: Boolean = false) {
        isPolyrhythmPrepared = isPolyrhythm
        countInBars = aids.countInBars
        trainer = aids.trainer.takeIf { it.isOn }
        setSectionLoop(aids.loopSections)
    }

    /** 템포 올리기를 멈추고 지금 속도를 이어 간다. */
    fun cancelTrainer() {
        live.isTrainerActive = false
    }

    /**
     * 곡의 구간을 올린다. 빈 목록이면 구간 없이 친다. 재생 중이면 다음 마디부터 첫 구간을 친다.
     * 켜면 대표 BPM과 리듬을 1구간에 맞춘다. 기록과 저장은 이 값을 쓴다.
     */
    fun setSections(sections: List<TempoSection>, isOn: Boolean = true) =
        editSections { it.copy(sections = sections, isOn = isOn && sections.isNotEmpty(), startIndex = 0) }

    fun setSectionsOn(isOn: Boolean) = editSections { it.copy(isOn = isOn && it.sections.isNotEmpty()) }

    /** 재생 중이면 다음 마디부터, 아니면 다음 재생부터 [index]번째 구간에서 시작한다. */
    fun startFromSection(index: Int) = editSections {
        it.copy(startIndex = index.coerceAtMost(it.sections.lastIndex).coerceAtLeast(0))
    }

    fun setSectionLoop(isLoop: Boolean) {
        live.loopSections = isLoop
        _state.update { it.copy(sections = it.sections.copy(isLoop = isLoop)) }
    }

    private fun editSections(transform: (SectionPlayback) -> SectionPlayback) = synchronized(settingsLock) {
        val updated = transform(_state.value.sections)
        // 끄면 들리는 구간 표시도 바로 지운다.
        _state.update { it.copy(sections = updated.copy(position = updated.position.takeIf { updated.isActive })) }
        if (updated.isActive) {
            cancelTrainer()
            val first = updated.sections.first()
            setSettings { it.copy(bpm = first.bpm, rhythm = first.rhythm) }
        }
        live.sections = if (updated.isActive) SectionPlan(updated.sections, updated.startIndex) else null
    }

    @Synchronized
    fun start() {
        val isPolyrhythm = isPolyrhythmPrepared
        isPolyrhythmPrepared = false
        if (thread != null) {
            if (_state.value.isPolyrhythmPlaying == isPolyrhythm) return
            // 폴리리듬이 울리는데 미니 메트로놈을 켠 경우처럼 종류가 다르면 갈아탄다.
            stop()
        }
        val bars = countInBars
        // 구간 재생이 템포 올리기보다 먼저다.
        val plan = trainer.takeIf { live.sections == null && !isPolyrhythm }
        countInBars = 0
        trainer = null
        live.isTrainerActive = plan != null
        if (plan != null) setSettings { it.copy(bpm = plan.startBpm) }
        val running = AtomicBoolean(true)
        val audioThread = Thread({ runAudioLoop(running, bars, plan, isPolyrhythm) }, "MetronomeAudio")
        session = running
        thread = audioThread
        _state.update { it.copy(isPlaying = true, isPolyrhythmPlaying = isPolyrhythm) }
        audioThread.start()
    }

    @Synchronized
    fun stop() {
        session?.set(false)
        thread?.join(STOP_JOIN_TIMEOUT_MS)
        session = null
        thread = null
        onStopped()
    }

    private fun onStopped() {
        _currentBeat.value = null
        _currentUpperBeat.value = null
        _state.update {
            it.copy(
                isPlaying = false,
                isPolyrhythmPlaying = false,
                isCountIn = false,
                sections = it.sections.copy(position = null)
            )
        }
    }

    /** 재생 중이면 다음 박부터 적용된다. 음량만 바로 적용된다. */
    fun updateSettings(transform: (MetronomeSettings) -> MetronomeSettings) = synchronized(settingsLock) {
        val before = live.settings.bpm
        setSettings(transform)
        // BPM을 직접 바꾸면 그 속도를 따른다.
        if (live.settings.bpm != before) cancelTrainer()
    }

    /** 재생 중이면 BPM과 소리는 다음 소리부터, 횟수는 다음 바퀴부터 적용된다. */
    fun updatePolyrhythm(transform: (Polyrhythm) -> Polyrhythm) = synchronized(settingsLock) {
        val updated = transform(live.polyrhythm).coerced()
        live.polyrhythm = updated
        _state.update { it.copy(polyrhythm = updated) }
    }

    private fun setSettings(transform: (MetronomeSettings) -> MetronomeSettings) = synchronized(settingsLock) {
        val updated = transform(live.settings).coerced()
        live.settings = updated
        _state.update { it.copy(settings = updated) }
    }

    // 오디오 스레드. 루프 안에서는 할당, 로그, 락을 쓰지 않는다.
    private fun runAudioLoop(running: AtomicBoolean, countInBars: Int, plan: TempoTrainer?, isPolyrhythm: Boolean) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val sampleRate = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
        val chunkFrames = sampleRate / CHUNKS_PER_SECOND
        val buffer = ShortArray(chunkFrames)
        val track = createTrack(sampleRate, chunkFrames)
        if (track == null) {
            running.set(false)
            onStopped()
            return
        }

        val beatEvents = BeatEventQueue()
        val clicks = BeatEventQueue()
        val clips = clipsFor(sampleRate)
        val renderer: ClickRenderer = if (isPolyrhythm) {
            PolyrhythmRenderer(PolyrhythmSequencer(sampleRate, countInBars), live, clips, beatEvents, clicks)
        } else {
            BeatRenderer(BeatSequencer(sampleRate, countInBars, plan), live, clips, beatEvents, clicks)
        }
        track.play()
        val syncThread = Thread({ runBeatSync(running, track, sampleRate, beatEvents, clicks) }, "MetronomeBeatSync")
        syncThread.start()
        // 끝까지 친 뒤에는 트랙에 남은 소리가 다 나갈 만큼 무음을 더 넣고 멈춘다.
        var framesToDrain = track.bufferSizeInFrames + chunkFrames
        while (running.get() && framesToDrain > 0) {
            renderer.render(buffer)
            if (track.write(buffer, 0, chunkFrames) < 0) break
            if (renderer.isFinished) framesToDrain -= chunkFrames
        }
        val endedByItself = running.getAndSet(false)
        syncThread.join()
        track.pause()
        track.flush()
        track.release()
        // 구간이 끝났거나 오류로 멈췄다. 서비스가 이 상태를 보고 내려간다.
        if (endedByItself) onStopped()
    }

    private fun clipsFor(sampleRate: Int): ClickClips =
        cachedClips?.takeIf { it.sampleRate == sampleRate } ?: ClickClips(sampleRate).also { cachedClips = it }

    // 버퍼에 쓴 시점이 아니라 실제로 소리가 나는 시점에 맞춰 현재 박을 내보낸다.
    private fun runBeatSync(
        running: AtomicBoolean,
        track: AudioTrack,
        sampleRate: Int,
        events: BeatEventQueue,
        clicks: BeatEventQueue
    ) {
        val timestamp = AudioTimestamp()
        while (running.get()) {
            val played = if (track.getTimestamp(timestamp)) {
                timestamp.framePosition + (System.nanoTime() - timestamp.nanoTime) * sampleRate / NANOS_PER_SECOND
            } else {
                track.playbackHeadPosition.toLong()
            }
            clicks.beatAt(played)
            if (clicks.audibleCount > 0) _clickCount.value = clicks.audibleCount
            val beat = events.beatAt(played)
            if (beat != BeatEventQueue.NONE && running.get()) {
                _currentBeat.value = beat
                _currentUpperBeat.value = events.audibleUpperBeat.takeIf { it != BeatEventQueue.NONE }
                _beatCount.value = events.audibleCount
                publish(events)
            }
            val observed = _currentBeat.subscriptionCount.value > 0
            Thread.sleep(if (observed) SYNC_INTERVAL_MS else IDLE_SYNC_INTERVAL_MS)
        }
    }

    // 들리는 박에 맞춰 예비 박 표시와 올라간 BPM을 알린다.
    private fun publish(events: BeatEventQueue) {
        if (_state.value.isCountIn != events.isAudibleCountIn) {
            _state.update { it.copy(isCountIn = events.isAudibleCountIn) }
        }
        synchronized(settingsLock) {
            if (live.isTrainerActive && live.settings.bpm != events.audibleBpm) {
                setSettings { it.copy(bpm = events.audibleBpm) }
            }
            publishSection(events.audibleSection, events.audibleSongBar)
        }
    }

    // settingsLock 안에서 부른다. 구간을 막 바꿨으면 아직 들리는 예전 구간은 알리지 않는다.
    private fun publishSection(section: Int, songBar: Int) {
        val playback = _state.value.sections
        if (!playback.isActive || section !in playback.sections.indices) return
        val position = playback.position
        if (position != null && position.index == section && position.bar == songBar) return
        _state.update { it.copy(sections = it.sections.copy(position = SectionPosition(section, songBar))) }
    }

    private fun createTrack(sampleRate: Int, chunkFrames: Int): AudioTrack? {
        val minBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufferBytes = maxOf(minBytes, chunkFrames * BYTES_PER_FRAME * BUFFER_CHUNKS)
        return try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
                .takeIf { it.state == AudioTrack.STATE_INITIALIZED }
        } catch (_: UnsupportedOperationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private companion object {
        const val CHUNKS_PER_SECOND = 100
        const val BUFFER_CHUNKS = 8
        const val BYTES_PER_FRAME = 2
        const val STOP_JOIN_TIMEOUT_MS = 500L
        const val SYNC_INTERVAL_MS = 5L
        const val IDLE_SYNC_INTERVAL_MS = 100L
        const val NANOS_PER_SECOND = 1_000_000_000L
    }
}
