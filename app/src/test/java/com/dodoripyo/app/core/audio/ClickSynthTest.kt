package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.ClickSound
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `클릭, 우드블록, 비프는 서로 다른 소리다`() {
        val clips = listOf(ClickSound.CLICK, ClickSound.WOOD, ClickSound.ELECTRONIC)
            .map { ClickSynth.create(it, ClickLevel.BEAT, 48_000) }

        assertFalse(clips[0].contentEquals(clips[1]))
        assertFalse(clips[0].contentEquals(clips[2]))
        assertFalse(clips[1].contentEquals(clips[2]))
    }
}
