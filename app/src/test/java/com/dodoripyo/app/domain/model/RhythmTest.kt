package com.dodoripyo.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RhythmTest {
    @Test
    fun `패턴마다 울리는 칸이 정해져 있다`() {
        val expected = listOf("x", "xx", "xxx", "xxxx", "x.x", "x..x", "x.xx", "xxx.", "xx.x", ".x")
        val actual = Rhythm.entries.map { rhythm ->
            (0 until rhythm.split).joinToString("") { if (rhythm.sounds(it)) "x" else "." }
        }

        assertEquals(expected, actual)
    }

    @Test
    fun `이름이 없으면 예전 세분박 수로 읽는다`() {
        val expected = listOf(Rhythm.QUARTER, Rhythm.EIGHTH, Rhythm.TRIPLET, Rhythm.SIXTEENTH)

        assertEquals(expected, (1..4).map { Rhythm.of(null, it) })
        assertEquals(Rhythm.SHUFFLE, Rhythm.of("SHUFFLE", 3))
    }

    @Test
    fun `강세는 글자로 바꿨다가 그대로 되돌린다`() {
        val accents = listOf(BeatAccent.ACCENT, BeatAccent.MUTE, BeatAccent.NORMAL)

        assertEquals("201", encodeAccents(accents))
        assertEquals(accents, decodeAccents("201"))
    }

    @Test
    fun `박 수가 다르거나 기본과 같은 강세는 비운다`() {
        val beats = 4
        val default = MetronomeSettings(beatsPerBar = beats).resolvedAccents()

        assertEquals(emptyList<BeatAccent>(), MetronomeSettings(accents = default).coerced().accents)
        assertEquals(emptyList<BeatAccent>(), MetronomeSettings(beatsPerBar = 3, accents = default).coerced().accents)
        assertEquals(
            legacyAccents(beats, false),
            MetronomeSettings(accents = legacyAccents(beats, false)).coerced().accents
        )
    }

    @Test
    fun `박자를 바꾸면 강세는 기본으로 돌아가고 같은 박자면 남는다`() {
        val tapped = MetronomeSettings().withAccentTapped(1)

        assertEquals(BeatAccent.MUTE, tapped.accent(1))
        assertEquals(BeatAccent.MUTE, tapped.withTimeSignature(4, 4).accent(1))
        assertEquals(emptyList<BeatAccent>(), tapped.withTimeSignature(5, 4).accents)
    }
}
