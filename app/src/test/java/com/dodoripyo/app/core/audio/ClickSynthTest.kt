package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.ClickSound
import kotlin.math.abs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClickSynthTest {
    private fun peak(clip: ShortArray) = clip.maxOf { abs(it.toInt()) }

    @Test
    fun `클릭의 길이는 30ms에 해당하는 샘플 수다`() {
        assertEquals(1_440, ClickSynth.create(ClickSound.CLICK, ClickLevel.BEAT, 48_000).size)
    }

    @Test
    fun `모든 소리는 클리핑 없이 나고 0으로 끝난다`() {
        ClickSound.entries.forEach { sound ->
            ClickLevel.entries.forEach { level ->
                val clip = ClickSynth.create(sound, level, 48_000)
                assertTrue("$sound $level", peak(clip) in 3_000 until Short.MAX_VALUE.toInt())
                assertEquals("$sound $level", 0, clip.last().toInt())
            }
        }
    }

    @Test
    fun `강박은 보통 박보다, 보통 박은 세분박보다 크다`() {
        val (accent, beat, sub) = ClickLevel.entries.map { peak(ClickSynth.create(ClickSound.CLICK, it, 48_000)) }

        assertTrue(accent > beat)
        assertTrue(beat > sub)
    }

    @Test
    fun `소리 10개가 모두 서로 다르다`() {
        val clips = ClickSound.entries.map { ClickSynth.create(it, ClickLevel.BEAT, 48_000).toList() }

        assertEquals(10, clips.toSet().size)
    }

    @Test
    fun `모든 소리는 강박과 보통 박의 음색이 다르다`() {
        ClickSound.entries.forEach { sound ->
            val (accent, beat) = listOf(ClickLevel.ACCENT, ClickLevel.BEAT)
                .map { crossings(ClickSynth.create(sound, it, 48_000)) }

            assertTrue("$sound $accent $beat", accent > beat * 1.1)
        }
    }

    @Test
    fun `미리듣기는 강박 한 번과 보통 박 세 번이다`() {
        val preview = ClickSynth.createPreview(ClickSound.COWBELL, 48_000)
        val interval = 16_800

        assertEquals(interval * 4, preview.size)
        val accent = ClickSynth.create(ClickSound.COWBELL, ClickLevel.ACCENT, 48_000)
        val beat = ClickSynth.create(ClickSound.COWBELL, ClickLevel.BEAT, 48_000)
        assertArrayEquals(accent, preview.copyOf(accent.size))
        (1..3).forEach { assertArrayEquals(beat, preview.copyOfRange(it * interval, it * interval + beat.size)) }
    }

    /** 부호가 바뀐 횟수. 높은 소리일수록 많다. */
    private fun crossings(clip: ShortArray) = clip.toList().zipWithNext().count { (a, b) -> (a < 0) != (b < 0) }
}
