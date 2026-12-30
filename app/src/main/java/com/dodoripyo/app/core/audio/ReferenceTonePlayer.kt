package com.dodoripyo.app.core.audio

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
        val created = createOneShotTrack(samples, sampleRate) ?: return
        track = created
        created.play()
    }

    @Synchronized
    fun stop() {
        track?.release()
        track = null
    }
}
