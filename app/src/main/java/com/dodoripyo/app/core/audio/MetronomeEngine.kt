package com.dodoripyo.app.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Process
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.PracticeAids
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
    val isCountIn: Boolean = false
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

    @Volatile
    private var settings = MetronomeSettings()

    // 화면 동기화 스레드가 BPM을 올릴 때도 쓴다. start/stop의 락을 함께 쓰면 정지할 때 서로 기다린다.
    private val settingsLock = Any()

    @Volatile
    private var isTrainerActive = false

    private var countInBars = 0
    private var trainer: TempoTrainer? = null

    private var session: AtomicBoolean? = null
    private var thread: Thread? = null

    /** 다음 [start] 한 번에만 쓰는 예비 박과 템포 올리기. */
    @Synchronized
    fun prepare(aids: PracticeAids) {
        countInBars = aids.countInBars
        trainer = aids.trainer.takeIf { it.isOn }
    }

    /** 템포 올리기를 멈추고 지금 속도를 이어 간다. */
    fun cancelTrainer() {
        isTrainerActive = false
    }

    @Synchronized
    fun start() {
        if (thread != null) return
        val bars = countInBars
        val plan = trainer
        countInBars = 0
        trainer = null
        isTrainerActive = plan != null
        if (plan != null) setSettings { it.copy(bpm = plan.startBpm) }
        val running = AtomicBoolean(true)
        val audioThread = Thread({ runAudioLoop(running, bars, plan) }, "MetronomeAudio")
        session = running
        thread = audioThread
        _state.update { it.copy(isPlaying = true) }
        audioThread.start()
    }

    @Synchronized
    fun stop() {
        session?.set(false)
        thread?.join(STOP_JOIN_TIMEOUT_MS)
        session = null
        thread = null
        _currentBeat.value = null
        _state.update { it.copy(isPlaying = false, isCountIn = false) }
    }

    /** 재생 중이면 다음 박부터 적용된다. 음량만 바로 적용된다. */
    fun updateSettings(transform: (MetronomeSettings) -> MetronomeSettings) = synchronized(settingsLock) {
        val before = settings.bpm
        setSettings(transform)
        // BPM을 직접 바꾸면 그 속도를 따른다.
        if (settings.bpm != before) cancelTrainer()
    }

    private fun setSettings(transform: (MetronomeSettings) -> MetronomeSettings) = synchronized(settingsLock) {
        val updated = transform(settings).coerced()
        settings = updated
        _state.update { it.copy(settings = updated) }
    }

    // 오디오 스레드. 루프 안에서는 할당, 로그, 락을 쓰지 않는다.
    private fun runAudioLoop(running: AtomicBoolean, countInBars: Int, plan: TempoTrainer?) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val sampleRate = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
        // clips[소리][세기]
        val clips = Array(ClickSound.entries.size) { sound ->
            Array(ClickLevel.entries.size) { level ->
                ClickSynth.create(ClickSound.entries[sound], ClickLevel.entries[level], sampleRate)
            }
        }
        val chunkFrames = sampleRate / CHUNKS_PER_SECOND
        val buffer = ShortArray(chunkFrames)
        val track = createTrack(sampleRate, chunkFrames)
        if (track == null) {
            running.set(false)
            _state.update { it.copy(isPlaying = false) }
            return
        }

        val sequencer = BeatSequencer(sampleRate, countInBars, plan)
        val beatEvents = BeatEventQueue()
        var framesFilled = 0L
        var untilNextClick = 0
        var clip = clips[0][0]
        var clipPos = -1
        track.play()
        val syncThread = Thread({ runBeatSync(running, track, sampleRate, beatEvents) }, "MetronomeBeatSync")
        syncThread.start()
        while (running.get()) {
            val volume = settings.volume
            for (i in buffer.indices) {
                if (untilNextClick <= 0) {
                    untilNextClick = sequencer.advance(settings, isTrainerActive)
                    if (sequencer.isBeatStart) {
                        beatEvents.offer(framesFilled, sequencer.beatIndex, sequencer.bpm, sequencer.isCountIn)
                    }
                    val level = sequencer.level
                    if (level == null) {
                        clipPos = -1
                    } else {
                        clip = clips[settings.sound.ordinal][level.ordinal]
                        clipPos = 0
                    }
                }
                if (clipPos >= 0) {
                    buffer[i] = (clip[clipPos] * volume).toInt().toShort()
                    clipPos++
                    if (clipPos >= clip.size) clipPos = -1
                } else {
                    buffer[i] = 0
                }
                untilNextClick--
                framesFilled++
            }
            if (track.write(buffer, 0, chunkFrames) < 0) break
        }
        val failed = running.getAndSet(false)
        syncThread.join()
        track.pause()
        track.flush()
        track.release()
        if (failed) {
            _currentBeat.value = null
            _state.update { it.copy(isPlaying = false) }
        }
    }

    // 버퍼에 쓴 시점이 아니라 실제로 소리가 나는 시점에 맞춰 현재 박을 내보낸다.
    private fun runBeatSync(running: AtomicBoolean, track: AudioTrack, sampleRate: Int, events: BeatEventQueue) {
        val timestamp = AudioTimestamp()
        while (running.get()) {
            val played = if (track.getTimestamp(timestamp)) {
                timestamp.framePosition + (System.nanoTime() - timestamp.nanoTime) * sampleRate / NANOS_PER_SECOND
            } else {
                track.playbackHeadPosition.toLong()
            }
            val beat = events.beatAt(played)
            if (beat != BeatEventQueue.NONE && running.get()) {
                _currentBeat.value = beat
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
            if (isTrainerActive && settings.bpm != events.audibleBpm) {
                setSettings { it.copy(bpm = events.audibleBpm) }
            }
        }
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
