package com.dodoripyo.app.core.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 지금 들리는 소리의 주파수(Hz). 음 이름은 기준음 설정에 따라 화면 쪽에서 정한다. */
data class TunerReading(val frequency: Double)

/**
 * 마이크를 읽어 음높이를 내보낸다. 읽기와 계산은 전용 스레드에서 한다.
 * 부르는 쪽이 RECORD_AUDIO 권한을 확인한 뒤 [start]하고, 화면을 떠나면 [stop]한다.
 */
@Singleton
class TunerEngine @Inject constructor() {
    private val _reading = MutableStateFlow<TunerReading?>(null)
    val reading: StateFlow<TunerReading?> = _reading.asStateFlow()

    private val _failed = MutableStateFlow(false)

    /** 마이크를 열지 못했거나 읽다가 끊겼으면 true. */
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    private var session: AtomicBoolean? = null
    private var thread: Thread? = null

    // 튜너 탭과 연습 화면이 같은 엔진을 쓴다. 화면이 바뀔 때 먼저 떠나는 쪽이 새 화면의 마이크를 끄지 않게 한다.
    private var owner: Any? = null

    /** [owner] 화면이 듣기 시작한다. 이미 듣고 있으면 넘겨받는다. */
    @Synchronized
    fun start(owner: Any) {
        this.owner = owner
        if (session?.get() == true) return
        close()
        _failed.value = false
        val running = AtomicBoolean(true)
        session = running
        thread = Thread({ runCaptureLoop(running) }, "TunerAudio").also { it.start() }
    }

    /** 돌아오기 전에 마이크를 놓는다. 다른 화면이 넘겨받았으면 그대로 둔다. */
    @Synchronized
    fun stop(owner: Any) {
        if (this.owner !== owner) return
        this.owner = null
        close()
    }

    private fun close() {
        session?.set(false)
        thread?.join(STOP_JOIN_TIMEOUT_MS)
        session = null
        thread = null
        _reading.value = null
    }

    private fun runCaptureLoop(running: AtomicBoolean) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val record = openRecord()
        if (record == null) {
            fail(running)
            return
        }
        try {
            record.startRecording()
            if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                analyze(record, running)
            }
        } finally {
            record.release()
        }
        // stop()이 아니라 오류로 끝난 경우
        if (running.get()) fail(running)
    }

    // 창의 절반씩 새로 읽어 겹쳐 계산한다(44.1kHz에서 약 46ms마다).
    private fun analyze(record: AudioRecord, running: AtomicBoolean) {
        val detector = PitchDetector()
        val smoother = PitchSmoother()
        val window = FloatArray(PitchDetector.BUFFER_SIZE)
        val hop = ShortArray(PitchDetector.BUFFER_SIZE / 2)
        while (running.get()) {
            var filled = 0
            while (filled < hop.size) {
                val read = record.read(hop, filled, hop.size - filled)
                if (read <= 0) return
                filled += read
            }
            window.copyInto(window, destinationOffset = 0, startIndex = hop.size)
            val start = window.size - hop.size
            for (i in hop.indices) window[start + i] = hop[i] / PCM_SCALE
            val frequency = smoother.add(detector.detect(window, SAMPLE_RATE)?.frequency)
            if (running.get()) _reading.value = frequency?.let(::TunerReading)
        }
    }

    private fun fail(running: AtomicBoolean) {
        running.set(false)
        _reading.value = null
        _failed.value = true
    }

    @SuppressLint("MissingPermission")
    private fun openRecord(): AudioRecord? {
        val minBytes = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBytes <= 0) return null
        return try {
            // VOICE_RECOGNITION은 자동 음량 조절 같은 후처리가 적어 음높이 측정에 맞다.
            val record = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBytes, PitchDetector.BUFFER_SIZE * BYTES_PER_SAMPLE * 2)
            )
            if (record.state == AudioRecord.STATE_INITIALIZED) {
                record
            } else {
                record.release()
                null
            }
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private companion object {
        /** 모든 기기가 지원하는 샘플레이트. */
        const val SAMPLE_RATE = 44_100
        const val BYTES_PER_SAMPLE = 2
        const val PCM_SCALE = 32_768f
        const val STOP_JOIN_TIMEOUT_MS = 500L
    }
}
