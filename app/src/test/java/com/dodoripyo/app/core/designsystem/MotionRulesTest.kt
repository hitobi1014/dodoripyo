package com.dodoripyo.app.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionRulesTest {
    @Test
    fun `숫자는 하나씩 바꿀 때만 굴러간다`() {
        val gate = RollGate(120)
        gate.update(120, 0)
        assertFalse(gate.isRolling)

        gate.update(121, 1_000)
        assertTrue(gate.isRolling)
        assertEquals(120, gate.from)

        // 슬라이더를 끌거나 빠르게 이어 누르는 중이다.
        gate.update(122, 1_100)
        assertFalse(gate.isRolling)
        gate.update(123, 1_200)
        assertFalse(gate.isRolling)

        gate.update(118, 1_500)
        assertTrue(gate.isRolling)
        assertEquals(123, gate.from)
    }

    @Test
    fun `박 칸은 어느 빠르기에서도 다음 박 전에 가라앉는다`() {
        (20..300).forEach { bpm ->
            val beatMs = 60_000 / bpm
            assertTrue(beatPulseMs(beatMs) in 1..180)
            assertTrue(beatPulseMs(beatMs) < beatMs)
        }
        assertEquals(180, beatPulseMs(1_000))
        assertEquals(120, beatPulseMs(200))
    }

    @Test
    fun `오가는 빛은 200 BPM까지만 보이고 박마다 반대쪽 끝에 있다`() {
        assertTrue(canSwing(60_000 / 200))
        assertFalse(canSwing(60_000 / 201))
        assertEquals(1f, swingEnd(1) + swingEnd(2), 0f)
        assertEquals(swingEnd(1), swingEnd(3), 0f)
    }
}
