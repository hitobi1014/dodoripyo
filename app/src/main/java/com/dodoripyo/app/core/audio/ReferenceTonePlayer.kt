package com.dodoripyo.app.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 기준음을 한 번 짧게 재생한다. 메트로놈과 다른 AudioTrack을 쓰고
 * 오디오 포커스를 요청하지 않아 함께 울릴 수 있다(D7).
 */
@Singleton
class ReferenceTonePlayer @Inject constructor() {
    private var track: AudioTrack? = null

    /** 재생 중에 다시 부르면 처음부터 다시 낸다. */
    @Synchronized
    fun play(frequency: Int) {
        stop()
        val sampleRate = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
        val samples = ReferenceToneSynth.create(frequency, sampleRate)
        val created = createTrack(sampleRate, samples.size * 2) ?: return
        if (created.write(samples, 0, samples.size) != samples.size) {
            created.release()
            return
        }
        track = created
        created.play()
    }

    @Synchronized
    fun stop() {
        track?.release()
        track = null
    }

    private fun createTrack(sampleRate: Int, bytes: Int): AudioTrack? = try {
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
            .setBufferSizeInBytes(bytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
    } catch (_: UnsupportedOperationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
