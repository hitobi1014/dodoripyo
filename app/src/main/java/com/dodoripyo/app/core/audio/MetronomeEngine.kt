package com.dodoripyo.app.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Process
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MetronomeEngineState(val isPlaying: Boolean = false, val bpm: Int = MetronomeEngine.DEFAULT_BPM)

/**
 * AudioTrack 스트리밍 모드로 클릭을 직접 합성해 재생하는 메트로놈 엔진.
 * 전용 오디오 스레드가 PCM 버퍼를 채우고, 박 위치는 샘플 수([BeatTimeline])로만 정한다.
 * 다른 앱 소리와 함께 재생하므로 오디오 포커스는 요청하지 않는다(D7).
 */
@Singleton
class MetronomeEngine @Inject constructor() {
    private val _state = MutableStateFlow(MetronomeEngineState())
    val state: StateFlow<MetronomeEngineState> = _state.asStateFlow()

    @Volatile
    private var bpm = DEFAULT_BPM

    @Volatile
    private var running = false
    private var thread: Thread? = null

    @Synchronized
    fun start() {
        if (thread != null) return
        running = true
        val audioThread = Thread({ runAudioLoop() }, "MetronomeAudio")
        thread = audioThread
        _state.update { it.copy(isPlaying = true) }
        audioThread.start()
    }

    @Synchronized
    fun stop() {
        running = false
        thread?.join(STOP_JOIN_TIMEOUT_MS)
        thread = null
        _state.update { it.copy(isPlaying = false) }
    }

    /** 재생 중이면 다음 박부터 적용된다. */
    fun setBpm(value: Int) {
        val clamped = value.coerceIn(MIN_BPM, MAX_BPM)
        bpm = clamped
        _state.update { it.copy(bpm = clamped) }
    }

    // 오디오 스레드. 루프 안에서는 할당, 로그, 락을 쓰지 않는다.
    private fun runAudioLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val sampleRate = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
        val click = ClickSynth.createClick(sampleRate)
        val chunkFrames = sampleRate / CHUNKS_PER_SECOND
        val buffer = ShortArray(chunkFrames)
        val track = createTrack(sampleRate, chunkFrames)
        if (track == null) {
            running = false
            _state.update { it.copy(isPlaying = false) }
            return
        }

        val timeline = BeatTimeline(sampleRate)
        var untilNextBeat = 0
        var clickPos = -1
        track.play()
        while (running) {
            for (i in buffer.indices) {
                if (untilNextBeat <= 0) {
                    clickPos = 0
                    untilNextBeat = timeline.nextIntervalSamples(bpm)
                }
                if (clickPos >= 0) {
                    buffer[i] = click[clickPos]
                    clickPos++
                    if (clickPos >= click.size) clickPos = -1
                } else {
                    buffer[i] = 0
                }
                untilNextBeat--
            }
            if (track.write(buffer, 0, chunkFrames) < 0) break
        }
        track.pause()
        track.flush()
        track.release()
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

    companion object {
        const val MIN_BPM = 30
        const val MAX_BPM = 300
        const val DEFAULT_BPM = 120
        private const val CHUNKS_PER_SECOND = 100
        private const val BUFFER_CHUNKS = 8
        private const val BYTES_PER_FRAME = 2
        private const val STOP_JOIN_TIMEOUT_MS = 500L
    }
}
