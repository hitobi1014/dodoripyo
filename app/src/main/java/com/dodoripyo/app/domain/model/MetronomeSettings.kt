package com.dodoripyo.app.domain.model

/** 메트로놈 설정. 엔진이 그대로 쓰고, 마지막 값은 DataStore에 남는다. [bpm]은 [bpmBasis] 음표를 1분에 몇 번 치는지다. */
data class MetronomeSettings(
    val bpm: Int = 120,
    val beatsPerBar: Int = 4,
    val subdivision: Int = 1,
    val accentFirst: Boolean = true,
    val sound: ClickSound = ClickSound.CLICK,
    val volume: Float = 1f,
    val beatUnit: Int = 4,
    val bpmBasis: BpmBasis = BpmBasis.BEAT
) {
    /** 1분에 울리는 박 수. 8분음표 박자에서 점4분음표 기준이면 [bpm]의 3배다(Q2). */
    val clickBpm: Int get() = if (beatUnit == 8 && bpmBasis == BpmBasis.DOTTED) bpm * 3 else bpm

    fun coerced() = copy(
        bpm = bpm.coerceIn(MIN_BPM, MAX_BPM),
        beatsPerBar = beatsPerBar.coerceIn(1, MAX_BEATS_PER_BAR),
        subdivision = subdivision.coerceIn(1, MAX_SUBDIVISION),
        volume = volume.coerceIn(0f, 1f),
        beatUnit = if (beatUnit in BEAT_UNITS) beatUnit else 4
    )

    companion object {
        val BEAT_UNITS = listOf(2, 4, 8)
        const val MIN_BPM = 20
        const val MAX_BPM = 300
        const val MAX_BEATS_PER_BAR = 12
        const val MAX_SUBDIVISION = 4
    }
}
