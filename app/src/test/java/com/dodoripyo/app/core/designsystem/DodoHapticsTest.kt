package com.dodoripyo.app.core.designsystem

import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DodoHapticsTest {
    private fun constants(sdk: Int) = DodoHaptic.entries.associateWith { hapticConstant(it, sdk) }

    @Test
    fun `안드로이드 14부터는 종류마다 제 값을 쓴다`() {
        val expected = mapOf(
            DodoHaptic.COMPLETE to HapticFeedbackConstants.CONFIRM,
            DodoHaptic.REJECT to HapticFeedbackConstants.REJECT,
            DodoHaptic.TOGGLE_ON to HapticFeedbackConstants.TOGGLE_ON,
            DodoHaptic.TOGGLE_OFF to HapticFeedbackConstants.TOGGLE_OFF,
            DodoHaptic.TICK to HapticFeedbackConstants.SEGMENT_TICK
        )

        assertEquals(expected, constants(34))
    }

    @Test
    fun `안드로이드 11부터 13까지는 완료와 거부만 새 값을 쓴다`() {
        listOf(30, 33).forEach { sdk ->
            assertEquals(HapticFeedbackConstants.CONFIRM, hapticConstant(DodoHaptic.COMPLETE, sdk))
            assertEquals(HapticFeedbackConstants.REJECT, hapticConstant(DodoHaptic.REJECT, sdk))
            assertEquals(HapticFeedbackConstants.CLOCK_TICK, hapticConstant(DodoHaptic.TOGGLE_ON, sdk))
            assertEquals(HapticFeedbackConstants.CLOCK_TICK, hapticConstant(DodoHaptic.TICK, sdk))
        }
    }

    @Test
    fun `그보다 낮은 버전은 예전부터 있던 값만 쓴다`() {
        val old = setOf(HapticFeedbackConstants.VIRTUAL_KEY, HapticFeedbackConstants.CLOCK_TICK)

        listOf(26, 29).forEach { sdk -> assertTrue(old.containsAll(constants(sdk).values)) }
    }

    @Test
    fun `메트로놈이 울리면 완료만, 튜너에서는 아무것도 진동하지 않는다`() {
        assertTrue(DodoHaptic.entries.all { HapticScope.ALL.allows(it) })
        assertEquals(listOf(DodoHaptic.COMPLETE), DodoHaptic.entries.filter { HapticScope.COMPLETE_ONLY.allows(it) })
        assertTrue(DodoHaptic.entries.none { HapticScope.NONE.allows(it) })
    }

    @Test
    fun `누른 뒤 곧 바뀐 것에만 한 번 반응한다`() {
        val gate = TapGate()
        assertFalse(gate.consume(0))

        gate.tap(100)
        assertTrue(gate.consume(150))
        assertFalse(gate.consume(160))

        gate.tap(1_000)
        assertFalse(gate.consume(2_001))
    }
}
