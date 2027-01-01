package com.dodoripyo.app.domain.progress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelGainTest {
    // 1레벨 0~55, 2레벨 55~120, 3레벨 120~195.
    private fun assertBar(level: Int, fraction: Float, bar: LevelBar) {
        assertEquals(level, bar.level)
        assertEquals(fraction, bar.fraction, 0.001f)
    }

    @Test
    fun `레벨이 그대로면 연습 전 값에서 이어서 찬다`() {
        val gain = LevelGain.of(beforeXp = 11, afterXp = 33)

        assertFalse(gain.isLevelUp)
        assertBar(1, 0.2f, gain.at(0f))
        assertBar(1, 0.4f, gain.at(0.5f))
        assertBar(1, 0.6f, gain.at(1f))
    }

    @Test
    fun `한 레벨 오르면 끝까지 찬 뒤 0에서 다시 찬다`() {
        val gain = LevelGain.of(beforeXp = 33, afterXp = 81)

        assertTrue(gain.isLevelUp)
        assertBar(1, 0.6f, gain.at(0f))
        // 0.6에서 1까지 0.4, 0에서 0.4까지 0.4를 간다.
        assertBar(1, 0.8f, gain.at(0.25f))
        assertBar(2, 0.2f, gain.at(0.75f))
        assertBar(2, 0.4f, gain.at(1f))
    }

    @Test
    fun `여러 레벨이 오르면 오른 만큼 되풀이한다`() {
        val gain = LevelGain.of(beforeXp = 0, afterXp = 195)

        assertEquals(4, gain.after.level)
        assertBar(1, 0.5f, gain.at(0.5f / 3))
        assertBar(2, 0.5f, gain.at(1.5f / 3))
        assertBar(3, 0.5f, gain.at(2.5f / 3))
        assertBar(4, 0f, gain.at(1f))
    }
}
