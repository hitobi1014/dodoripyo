package com.dodoripyo.app.domain.model

/** 메트로놈 설정. 엔진이 그대로 쓰고, 마지막 값은 DataStore에 남는다. 박 단위는 4분음표 고정. */
data class MetronomeSettings(
    val bpm: Int = 120,
    val beatsPerBar: Int = 4,
    val subdivision: Int = 1,
    val accentFirst: Boolean = true,
    val sound: ClickSound = ClickSound.CLICK,
    val volume: Float = 1f
) {
    fun coerced() = copy(
        bpm = bpm.coerceIn(MIN_BPM, MAX_BPM),
        beatsPerBar = beatsPerBar.coerceIn(1, MAX_BEATS_PER_BAR),
        subdivision = subdivision.coerceIn(1, MAX_SUBDIVISION),
        volume = volume.coerceIn(0f, 1f)
    )

    companion object {
        const val MIN_BPM = 20
        const val MAX_BPM = 300
        const val MAX_BEATS_PER_BAR = 12
        const val MAX_SUBDIVISION = 4
    }
}
