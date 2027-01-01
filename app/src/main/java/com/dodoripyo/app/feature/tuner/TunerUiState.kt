package com.dodoripyo.app.feature.tuner

import com.dodoripyo.app.core.designsystem.MicPermission
import com.dodoripyo.app.core.designsystem.PitchReading
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.InstrumentKey

data class TunerUiState(
    val permission: MicPermission = MicPermission.UNKNOWN,
    val micFailed: Boolean = false,
    val pitch: PitchReading = PitchReading(),
    val a4Hz: Int = 440,
    /** 직접 고른 악기의 조. null이면 [instrument]의 조다. */
    val selectedKey: InstrumentKey? = null,
    /** 지금 연습 중인 악기. 연습 중이 아니면 기본 악기다. */
    val instrument: Instrument? = null
) {
    /** 마이크로 듣고 있는지. */
    val isListening: Boolean get() = permission == MicPermission.GRANTED && !micFailed
}

/** 화면이 한 번만 처리할 일. */
enum class TunerEffect { REQUEST_MIC_PERMISSION }
