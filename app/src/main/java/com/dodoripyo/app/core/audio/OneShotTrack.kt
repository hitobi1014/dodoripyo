package com.dodoripyo.app.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/** [samples]를 한 번 들려줄 트랙. 메트로놈과 따로 울리고 오디오 포커스를 요청하지 않는다(D7). 못 만들면 null. */
internal fun createOneShotTrack(samples: ShortArray, sampleRate: Int): AudioTrack? {
    val track = try {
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
            .setBufferSizeInBytes(samples.size * Short.SIZE_BYTES)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
    } catch (_: UnsupportedOperationException) {
        return null
    } catch (_: IllegalArgumentException) {
        return null
    }
    if (track.write(samples, 0, samples.size) == samples.size) return track
    track.release()
    return null
}
