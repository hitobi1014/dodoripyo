package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PolyrhythmLine
import kotlin.math.abs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PolyrhythmRendererTest {
    private val loud = Polyrhythm(
        bpm = 60,
        upper = PolyrhythmLine(3, ClickSound.ELECTRONIC),
        lower = PolyrhythmLine(2, ClickSound.ELECTRONIC)
    )

    private fun render(frames: Int, events: BeatEventQueue = BeatEventQueue(), at: (Int) -> Polyrhythm): ShortArray {
        val live = LiveMetronome()
        val renderer = PolyrhythmRenderer(PolyrhythmSequencer(48_000), live, ClickClips(48_000), events)
        val chunk = ShortArray(480)
        return ShortArray(frames).also { all ->
            for (start in 0 until frames step chunk.size) {
                live.polyrhythm = at(start)
                renderer.render(chunk)
                chunk.copyInto(all, start)
            }
        }
    }

    @Test
    fun `같은 소리가 겹쳐도 최대 크기를 넘거나 뒤집히지 않는다`() {
        val both = render(4_800) { loud }
        val one = render(4_800) { loud.copy(upper = loud.upper.copy(isOn = false)) }

        val peak = both.maxOf { abs(it.toInt()) }
        assertTrue("$peak", peak in 30_000 until Short.MAX_VALUE.toInt())
        // 잘리거나 넘쳐서 부호가 바뀐 샘플이 없다.
        both.indices.forEach { i -> assertTrue(both[i] * one[i] >= 0) }
    }

    @Test
    fun `크기 제한은 작은 소리를 건드리지 않고 순서를 지킨다`() {
        assertEquals(20_000f, PolyrhythmRenderer.limit(20_000f), 0f)
        val sizes = (0..70_000 step 1_000).map { PolyrhythmRenderer.limit(it.toFloat()) }
        assertEquals(sizes.sorted(), sizes)
        assertTrue(sizes.last() < Short.MAX_VALUE)
        assertEquals(-PolyrhythmRenderer.limit(50_000f), PolyrhythmRenderer.limit(-50_000f), 0f)
    }

    @Test
    fun `한 줄을 껐다 켜도 다른 줄과 박 위치는 그대로다`() {
        val muted = loud.copy(upper = loud.upper.copy(isOn = false))
        val steady = render(192_000) { loud }
        // 둘째 박(아랫줄 48,000) 앞뒤로 윗줄을 껐다가 다음 바퀴 전에 켠다.
        val toggled = render(192_000) { if (it in 24_000 until 90_000) muted else loud }

        // 꺼진 동안 윗줄(32,000)만 조용하고
        assertTrue(toggled.slice(32_000 until 36_000).all { it == 0.toShort() })
        // 아랫줄과 다음 바퀴는 같다.
        assertArrayEquals(steady.copyOfRange(48_000, 52_000), toggled.copyOfRange(48_000, 52_000))
        assertArrayEquals(steady.copyOfRange(96_000, 192_000), toggled.copyOfRange(96_000, 192_000))
    }

    @Test
    fun `줄마다 지금 치는 칸을 알린다`() {
        val events = BeatEventQueue()
        render(96_000, events) { loud }

        val slots = listOf(0L, 32_000L, 48_000L, 64_000L).map { events.beatAt(it) to events.audibleUpperBeat }
        assertEquals(listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2), slots)
    }
}
