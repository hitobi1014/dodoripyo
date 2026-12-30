package com.dodoripyo.app.domain.model

/** 곡의 메트로놈 설정을 [settings]에 적용한다. 음량은 곡과 상관없이 유지한다. */
fun Song.applyTo(settings: MetronomeSettings): MetronomeSettings = settings.copy(
    bpm = bpm,
    beatsPerBar = beatsPerBar,
    beatUnit = beatUnit,
    bpmBasis = bpmBasis,
    rhythm = rhythm,
    accents = accents,
    sound = sound
)

/** 구간을 바꾸고 대표 BPM과 리듬을 1구간에 맞춘다. 비우면 두 값은 그대로다. */
fun Song.withSections(sections: List<TempoSection>): Song {
    val first = sections.firstOrNull() ?: return copy(sections = emptyList())
    return copy(sections = sections, bpm = first.bpm, rhythm = first.rhythm)
}

/**
 * 지금 메트로놈 설정을 담은 곡을 만든다. 제목 같은 곡 정보는 그대로다.
 * 구간이 있는 곡은 BPM과 리듬을 구간에서 정하므로 박자와 강세, 소리만 담는다.
 */
fun Song.withMetronome(settings: MetronomeSettings): Song = copy(
    bpm = settings.bpm,
    beatsPerBar = settings.beatsPerBar,
    beatUnit = settings.beatUnit,
    bpmBasis = settings.bpmBasis,
    rhythm = settings.rhythm,
    accents = settings.accents,
    sound = settings.sound
).withSections(sections)
