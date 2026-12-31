package com.dodoripyo.app.core.designsystem

import androidx.annotation.ArrayRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.progress.LevelIcon

/** 얼굴의 위치와 모양. 좌표는 그림의 뷰포트(120 × 140) 기준이고 [gap]은 가운데에서 눈까지의 거리다. */
internal data class LevelFace(
    val x: Float,
    val y: Float,
    val scale: Float,
    val gap: Float,
    val isOpen: Boolean = false,
    val hasCheeks: Boolean = true,
    /** 몸이 어두워 눈과 입을 희게 그린다. */
    val isLight: Boolean = false
)

/** 악기 하나의 그림, 이름, 말, 소개. [face]가 null이면 얼굴이 그림 안에 있다. */
internal class LevelArt(
    @param:DrawableRes val body: Int,
    @param:StringRes val name: Int,
    @param:ArrayRes val lines: Int,
    @param:StringRes val intro: Int,
    val face: LevelFace?
)

internal fun levelArt(icon: LevelIcon): LevelArt = when (icon) {
    LevelIcon.TRIANGLE -> LevelArt(
        R.drawable.ic_level_triangle,
        R.string.level_icon_triangle,
        R.array.level_lines_triangle,
        R.string.level_intro_triangle,
        LevelFace(60f, 102f, 1f, 11f)
    )

    LevelIcon.TAMBOURINE -> LevelArt(
        R.drawable.ic_level_tambourine,
        R.string.level_icon_tambourine,
        R.array.level_lines_tambourine,
        R.string.level_intro_tambourine,
        LevelFace(60f, 91f, 1f, 11f, isOpen = true)
    )

    LevelIcon.CASTANETS -> LevelArt(
        R.drawable.ic_level_castanets,
        R.string.level_icon_castanets,
        R.array.level_lines_castanets,
        R.string.level_intro_castanets,
        LevelFace(60f, 108f, 1f, 13f, isOpen = true)
    )

    LevelIcon.SNARE_DRUM -> LevelArt(
        R.drawable.ic_level_snare_drum,
        R.string.level_icon_snare_drum,
        R.array.level_lines_snare_drum,
        R.string.level_intro_snare_drum,
        LevelFace(60f, 111f, 1f, 14f)
    )

    LevelIcon.XYLOPHONE -> LevelArt(
        R.drawable.ic_level_xylophone,
        R.string.level_icon_xylophone,
        R.array.level_lines_xylophone,
        R.string.level_intro_xylophone,
        LevelFace(62f, 97f, 1f, 15f)
    )

    LevelIcon.CYMBALS -> LevelArt(
        R.drawable.ic_level_cymbals,
        R.string.level_icon_cymbals,
        R.array.level_lines_cymbals,
        R.string.level_intro_cymbals,
        LevelFace(46f, 90f, 1f, 11f, isOpen = true)
    )

    LevelIcon.BASS_DRUM -> LevelArt(
        R.drawable.ic_level_bass_drum,
        R.string.level_icon_bass_drum,
        R.array.level_lines_bass_drum,
        R.string.level_intro_bass_drum,
        LevelFace(60f, 88f, 1f, 13f)
    )

    LevelIcon.FLUTE -> LevelArt(
        R.drawable.ic_level_flute,
        R.string.level_icon_flute,
        R.array.level_lines_flute,
        R.string.level_intro_flute,
        LevelFace(63f, 84f, 0.78f, 10f, hasCheeks = false)
    )

    LevelIcon.VIOLIN -> LevelArt(
        R.drawable.ic_level_violin,
        R.string.level_icon_violin,
        R.array.level_lines_violin,
        R.string.level_intro_violin,
        LevelFace(55.5f, 111.5f, 0.9f, 13f)
    )

    LevelIcon.CLARINET -> LevelArt(
        R.drawable.ic_level_clarinet,
        R.string.level_icon_clarinet,
        R.array.level_lines_clarinet,
        R.string.level_intro_clarinet,
        LevelFace(62f, 78f, 0.72f, 9f, hasCheeks = false, isLight = true)
    )

    LevelIcon.PIANO -> LevelArt(
        R.drawable.ic_level_piano,
        R.string.level_icon_piano,
        R.array.level_lines_piano,
        R.string.level_intro_piano,
        LevelFace(60f, 94f, 1f, 14f, isOpen = true)
    )

    LevelIcon.TRUMPET -> LevelArt(
        R.drawable.ic_level_trumpet,
        R.string.level_icon_trumpet,
        R.array.level_lines_trumpet,
        R.string.level_intro_trumpet,
        LevelFace(78f, 97f, 1f, 8f)
    )

    LevelIcon.CELLO -> LevelArt(
        R.drawable.ic_level_cello,
        R.string.level_icon_cello,
        R.array.level_lines_cello,
        R.string.level_intro_cello,
        LevelFace(60f, 107f, 1f, 14f)
    )

    LevelIcon.SAXOPHONE -> LevelArt(
        R.drawable.ic_level_saxophone,
        R.string.level_icon_saxophone,
        R.array.level_lines_saxophone,
        R.string.level_intro_saxophone,
        LevelFace(91f, 87f, 0.62f, 10f)
    )

    LevelIcon.VIOLA -> LevelArt(
        R.drawable.ic_level_viola,
        R.string.level_icon_viola,
        R.array.level_lines_viola,
        R.string.level_intro_viola,
        LevelFace(56f, 111f, 0.95f, 12f)
    )

    LevelIcon.TROMBONE -> LevelArt(
        R.drawable.ic_level_trombone,
        R.string.level_icon_trombone,
        R.array.level_lines_trombone,
        R.string.level_intro_trombone,
        LevelFace(59f, 73f, 0.62f, 10f)
    )

    LevelIcon.CONTRABASS -> LevelArt(
        R.drawable.ic_level_contrabass,
        R.string.level_icon_contrabass,
        R.array.level_lines_contrabass,
        R.string.level_intro_contrabass,
        LevelFace(60f, 109f, 1f, 15f)
    )

    LevelIcon.HORN -> LevelArt(
        R.drawable.ic_level_horn,
        R.string.level_icon_horn,
        R.array.level_lines_horn,
        R.string.level_intro_horn,
        LevelFace(82f, 104f, 0.86f, 11f, isOpen = true)
    )

    LevelIcon.OBOE -> LevelArt(
        R.drawable.ic_level_oboe,
        R.string.level_icon_oboe,
        R.array.level_lines_oboe,
        R.string.level_intro_oboe,
        LevelFace(58f, 79f, 0.62f, 9f, hasCheeks = false, isLight = true)
    )

    LevelIcon.TUBA -> LevelArt(
        R.drawable.ic_level_tuba,
        R.string.level_icon_tuba,
        R.array.level_lines_tuba,
        R.string.level_intro_tuba,
        LevelFace(60f, 103f, 1f, 13f, isOpen = true)
    )

    LevelIcon.TIMPANI -> LevelArt(
        R.drawable.ic_level_timpani,
        R.string.level_icon_timpani,
        R.array.level_lines_timpani,
        R.string.level_intro_timpani,
        LevelFace(60f, 104f, 1f, 14f)
    )

    LevelIcon.HANDBELL -> LevelArt(
        R.drawable.ic_level_handbell,
        R.string.level_icon_handbell,
        R.array.level_lines_handbell,
        R.string.level_intro_handbell,
        LevelFace(60f, 94f, 1f, 13f)
    )

    LevelIcon.EUPHONIUM -> LevelArt(
        R.drawable.ic_level_euphonium,
        R.string.level_icon_euphonium,
        R.array.level_lines_euphonium,
        R.string.level_intro_euphonium,
        LevelFace(67f, 105f, 1f, 12f)
    )

    LevelIcon.BASSOON -> LevelArt(
        R.drawable.ic_level_bassoon,
        R.string.level_icon_bassoon,
        R.array.level_lines_bassoon,
        R.string.level_intro_bassoon,
        LevelFace(50f, 82f, 0.72f, 9f, hasCheeks = false, isLight = true)
    )

    LevelIcon.BATON -> LevelArt(
        R.drawable.ic_level_baton,
        R.string.level_icon_baton,
        R.array.level_lines_baton,
        R.string.level_intro_baton,
        LevelFace(39f, 107f, 1f, 11f, isOpen = true)
    )

    LevelIcon.HARP -> LevelArt(
        R.drawable.ic_level_harp,
        R.string.level_icon_harp,
        R.array.level_lines_harp,
        R.string.level_intro_harp,
        LevelFace(45f, 119f, 0.86f, 13f)
    )

    LevelIcon.ORCHESTRA -> LevelArt(
        R.drawable.ic_level_orchestra,
        R.string.level_icon_orchestra,
        R.array.level_lines_orchestra,
        R.string.level_intro_orchestra,
        null
    )
}
