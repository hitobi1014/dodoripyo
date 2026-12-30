package com.dodoripyo.app.core.audio

import android.media.AudioManager
import android.media.AudioTrack
import com.dodoripyo.app.domain.model.ClickSound
import javax.inject.Inject
import javax.inject.Singleton

/** 소리를 고를 때 강박 한 번과 보통 박 세 번을 들려준다. */
@Singleton
class ClickPreviewPlayer @Inject constructor() {
    private var track: AudioTrack? = null

    /** 들려주는 중에 다시 부르면 앞 소리를 멈추고 새로 낸다. */
    @Synchronized
    fun play(sound: ClickSound, volume: Float = 1f) {
        stop()
        val sampleRate = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
        // 오디오 장치를 못 읽으면 0 이하가 온다. 미리듣기만 건너뛴다.
        if (sampleRate <= 0) return
        val created = createOneShotTrack(ClickSynth.createPreview(sound, sampleRate), sampleRate) ?: return
        created.setVolume(volume)
        track = created
        created.play()
    }

    @Synchronized
    fun stop() {
        track?.release()
        track = null
    }
}
