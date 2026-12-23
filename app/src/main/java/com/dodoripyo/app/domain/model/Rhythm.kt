package com.dodoripyo.app.domain.model

/**
 * 한 박을 [split]칸으로 나누고 그중 [mask]에 켜진 칸만 울리는 리듬. 비트 i가 i번째 칸이다.
 * 모든 박에 같은 리듬을 쓴다.
 */
enum class Rhythm(val split: Int, private val mask: Int) {
    QUARTER(1, 0b1),
    EIGHTH(2, 0b11),
    TRIPLET(3, 0b111),
    SIXTEENTH(4, 0b1111),

    /** 셋잇단의 첫째와 셋째 (스윙). */
    SHUFFLE(3, 0b101),

    /** 점8분 + 16분. */
    DOTTED_EIGHTH(4, 0b1001),

    /** 8분 + 16분 + 16분. */
    EIGHTH_SIXTEENTHS(4, 0b1101),

    /** 16분 + 16분 + 8분. */
    SIXTEENTHS_EIGHTH(4, 0b0111),

    /** 16분 + 8분 + 16분 (당김음). */
    SYNCOPATION(4, 0b1011),

    /** 뒷박만. */
    OFFBEAT(2, 0b10);

    fun sounds(slot: Int): Boolean = mask and (1 shl slot) != 0

    /** 박 안에서 처음 울리는 칸. 그 칸을 박 소리로 낸다. */
    val firstSlot: Int get() = mask.countTrailingZeroBits()

    companion object {
        /** 리듬 이름이 없던 때 저장한 세분박 수(1~4)를 리듬으로 바꾼다. */
        fun ofSubdivision(subdivision: Int): Rhythm = when (subdivision.coerceIn(1, 4)) {
            1 -> QUARTER
            2 -> EIGHTH
            3 -> TRIPLET
            else -> SIXTEENTH
        }

        fun of(name: String?, subdivision: Int): Rhythm =
            entries.firstOrNull { it.name == name } ?: ofSubdivision(subdivision)
    }
}
