package com.dodoripyo.app.domain.model

/** 메트로놈 설정. 엔진이 그대로 쓰고, 마지막 값은 DataStore에 남는다. [bpm]은 [bpmBasis] 음표를 1분에 몇 번 치는지다. */
data class MetronomeSettings(
    val bpm: Int = 120,
    val beatsPerBar: Int = 4,
    val rhythm: Rhythm = Rhythm.QUARTER,
    /** 박별 강세. 비어 있으면 박자의 기본 강세다. */
    val accents: List<BeatAccent> = emptyList(),
    val sound: ClickSound = ClickSound.CLICK,
    val volume: Float = 1f,
    val beatUnit: Int = 4,
    val bpmBasis: BpmBasis = BpmBasis.BEAT
) {
    /** 1분에 울리는 박 수. 8분음표 박자에서 점4분음표 기준이면 [bpm]의 3배다(Q2). */
    val clickBpm: Int get() = if (beatUnit == 8 && bpmBasis == BpmBasis.DOTTED) bpm * 3 else bpm

    /** [beat](0부터)의 세기. 오디오 스레드에서도 부르므로 할당하지 않는다. */
    fun accent(beat: Int): BeatAccent =
        if (accents.size == beatsPerBar) accents[beat] else meterAccent(beat, beatsPerBar, beatUnit)

    fun resolvedAccents(): List<BeatAccent> = resolveAccents(accents, beatsPerBar, beatUnit)

    val subdivision: Int get() = rhythm.split

    val accentFirst: Boolean get() = accent(0) == BeatAccent.ACCENT

    fun withSubdivision(subdivision: Int) = copy(rhythm = Rhythm.ofSubdivision(subdivision))

    fun withAccentFirst(isOn: Boolean) = copy(accents = if (isOn) emptyList() else legacyAccents(beatsPerBar, false))

    /** 범위를 맞춘다. 박 수가 안 맞거나 기본과 같은 강세는 비워 둔다. */
    fun coerced(): MetronomeSettings {
        val beats = beatsPerBar.coerceIn(1, MAX_BEATS_PER_BAR)
        val unit = if (beatUnit in BEAT_UNITS) beatUnit else 4
        return copy(
            bpm = bpm.coerceIn(MIN_BPM, MAX_BPM),
            beatsPerBar = beats,
            accents = canonicalAccents(accents, beats, unit),
            volume = volume.coerceIn(0f, 1f),
            beatUnit = unit
        )
    }

    companion object {
        val BEAT_UNITS = listOf(2, 4, 8, 16)
        const val MIN_BPM = 20
        const val MAX_BPM = 300
        const val MAX_BEATS_PER_BAR = 16
    }
}
