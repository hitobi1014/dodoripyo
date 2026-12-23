package com.dodoripyo.app.domain.model

/** 항목이나 세션 칸에 남긴 메트로놈 설정. */
data class SavedMetronome(
    val bpm: Int,
    val beatsPerBar: Int,
    val subdivision: Int,
    val sound: ClickSound? = null,
    /** 아래 셋은 예전에 남긴 기록에는 없다. */
    val beatUnit: Int? = null,
    val rhythm: Rhythm? = null,
    val accents: List<BeatAccent>? = null
)

/** 현재 항목의 메트로놈 기본값을 고를 때 보는 것들. */
data class MetronomeSource(
    val songId: String?,
    /** 이번 세션에서 이 칸에 마지막으로 쓴 값. */
    val inSession: SavedMetronome?,
    /** 항목에 남은 마지막 값. */
    val last: SavedMetronome?
)

/**
 * 항목에 쓸 설정(Q22). 이번 세션에서 쓰던 값이 있으면 그 값, 없으면 곡 항목은 곡 설정,
 * 그 외는 항목의 마지막 값, 그것도 없으면 앱 기본값이다. 음량은 [current]를 따른다.
 */
fun itemMetronomeSettings(
    current: MetronomeSettings,
    source: MetronomeSource,
    song: Song?,
    defaultSound: ClickSound
): MetronomeSettings {
    val defaults = MetronomeSettings(sound = defaultSound, volume = current.volume)
    val base = song?.applyTo(defaults) ?: defaults
    val saved = source.inSession ?: source.last.takeIf { song == null } ?: return base
    return base.copy(
        bpm = saved.bpm,
        beatsPerBar = saved.beatsPerBar,
        beatUnit = saved.beatUnit ?: base.beatUnit,
        rhythm = saved.rhythm ?: Rhythm.ofSubdivision(saved.subdivision),
        accents = saved.accents ?: legacyAccents(saved.beatsPerBar, base.accentFirst),
        sound = saved.sound ?: source.last?.sound ?: base.sound
    ).coerced()
}
