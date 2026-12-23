package com.dodoripyo.app.domain.model

/** 박 하나의 세기. 저장할 때 선언 순서(0, 1, 2)를 쓰므로 순서를 바꾸지 않는다. */
enum class BeatAccent {
    MUTE,
    NORMAL,
    ACCENT;

    /** 박 칸을 누를 때 강 → 보통 → 소리 없음 순서로 돈다. */
    fun next(): BeatAccent = when (this) {
        ACCENT -> NORMAL
        NORMAL -> MUTE
        MUTE -> ACCENT
    }
}

/** 박자의 기본 강세. 첫 박이 강이고 6/8, 9/8, 12/8은 3박 묶음의 첫 박도 강이다. */
fun meterAccent(beat: Int, beatsPerBar: Int, beatUnit: Int): BeatAccent {
    val isCompound = beatUnit == 8 && beatsPerBar > 3 && beatsPerBar % 3 == 0
    return if (beat == 0 || (isCompound && beat % 3 == 0)) BeatAccent.ACCENT else BeatAccent.NORMAL
}

/** 박별 강세가 없던 때의 값. 첫 박 강조만 있었다. */
fun legacyAccents(beatsPerBar: Int, accentFirst: Boolean): List<BeatAccent> =
    List(beatsPerBar) { if (it == 0 && accentFirst) BeatAccent.ACCENT else BeatAccent.NORMAL }

/** 비어 있거나 박 수가 안 맞으면 박자의 기본 강세로 채운다. */
fun resolveAccents(accents: List<BeatAccent>, beatsPerBar: Int, beatUnit: Int): List<BeatAccent> =
    if (accents.size == beatsPerBar) accents else List(beatsPerBar) { meterAccent(it, beatsPerBar, beatUnit) }

/** 기본과 같은 강세는 비워 둔다. 같은 소리면 같은 값이 되게 한다. */
fun canonicalAccents(accents: List<BeatAccent>, beatsPerBar: Int, beatUnit: Int): List<BeatAccent> {
    val isDefault = accents.size != beatsPerBar ||
        accents.indices.all { accents[it] == meterAccent(it, beatsPerBar, beatUnit) }
    return if (isDefault) emptyList() else accents
}

fun encodeAccents(accents: List<BeatAccent>): String = accents.joinToString("") { it.ordinal.toString() }

fun decodeAccents(text: String?): List<BeatAccent>? =
    text?.map { BeatAccent.entries.getOrElse(it.digitToIntOrNull() ?: 1) { BeatAccent.NORMAL } }
