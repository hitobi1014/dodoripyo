package com.dodoripyo.app.domain.progress

import org.junit.Assert.assertEquals
import org.junit.Test

class LevelCalculatorTest {
    private fun level(xp: Int) = LevelCalculator.progress(xp).level

    @Test
    fun `XP가 없어도 1레벨이고 2레벨까지 40이 남는다`() {
        val progress = LevelCalculator.progress(0)

        assertEquals(1, progress.level)
        assertEquals(40, progress.nextLevelXp)
        assertEquals(40, progress.remainingXp)
        assertEquals(0f, progress.fraction, 0f)
    }

    @Test
    fun `레벨 구간의 끝에서 바뀐다`() {
        assertEquals(1, level(39))
        assertEquals(2, level(40))
        assertEquals(2, level(89))
        assertEquals(3, level(90))
        assertEquals(9, level(999))
        assertEquals(10, level(1_000))
        assertEquals(29, level(8_999))
        assertEquals(30, level(9_000))
    }

    @Test
    fun `진행률은 지금 레벨 구간 안에서 센다`() {
        // 7레벨은 490부터 640 전까지다.
        val progress = LevelCalculator.progress(565)

        assertEquals(7, progress.level)
        assertEquals(640, progress.nextLevelXp)
        assertEquals(75, progress.remainingXp)
        assertEquals(0.5f, progress.fraction, 0.0001f)
        assertEquals(0f, LevelCalculator.progress(490).fraction, 0f)
        assertEquals(0.5f, LevelCalculator.progress(20).fraction, 0.0001f)
    }

    @Test
    fun `칭호는 레벨 구간을 따른다`() {
        val expected = mapOf(
            1 to Title.BEGINNER,
            4 to Title.BEGINNER,
            5 to Title.STUDENT,
            9 to Title.STUDENT,
            10 to Title.PERFORMER,
            19 to Title.PERFORMER,
            20 to Title.SKILLED,
            29 to Title.SKILLED,
            30 to Title.MAESTRO,
            99 to Title.MAESTRO
        )

        assertEquals(expected, expected.mapValues { LevelCalculator.title(it.key) })
    }
}
