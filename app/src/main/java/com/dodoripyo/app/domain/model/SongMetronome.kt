package com.dodoripyo.app.domain.model

/** 곡의 메트로놈 설정을 [settings]에 적용한다. 음량은 곡과 상관없이 유지한다. */
fun Song.applyTo(settings: MetronomeSettings): MetronomeSettings = settings.copy(
    bpm = bpm,
    beatsPerBar = beatsPerBar,
    beatUnit = beatUnit,
    bpmBasis = bpmBasis,
    subdivision = subdivision,
    accentFirst = accentFirst,
    sound = sound
)

/** 지금 메트로놈 설정을 담은 곡을 만든다. 제목 같은 곡 정보는 그대로다. */
fun Song.withMetronome(settings: MetronomeSettings): Song = copy(
    bpm = settings.bpm,
    beatsPerBar = settings.beatsPerBar,
    beatUnit = settings.beatUnit,
    bpmBasis = settings.bpmBasis,
    subdivision = settings.subdivision,
    accentFirst = settings.accentFirst,
    sound = settings.sound
)
