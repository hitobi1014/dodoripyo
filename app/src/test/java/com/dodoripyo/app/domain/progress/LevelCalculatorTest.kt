package com.dodoripyo.app.domain.progress

import org.junit.Assert.assertEquals
import org.junit.Test

class LevelCalculatorTest {
    private fun level(xp: Int) = LevelCalculator.progress(xp).level

    @Test
    fun `XP가 없어도 1레벨이고 2레벨까지 55가 남는다`() {
        val progress = LevelCalculator.progress(0)

        assertEquals(1, progress.level)
        assertEquals(55, progress.nextLevelXp)
        assertEquals(55, progress.remainingXp)
        assertEquals(0f, progress.fraction, 0f)
    }

    @Test
    fun `레벨 구간의 끝에서 바뀐다`() {
        assertEquals(1, level(54))
        assertEquals(2, level(55))
        assertEquals(3, level(194))
        assertEquals(4, level(195))
        assertEquals(9, level(854))
        assertEquals(10, level(855))
    }

    @Test
    fun `모든 레벨이 누적 XP에 닿는 순간 오른다`() {
        (1..200).forEach { steps ->
            val xp = 5 * steps * steps + 50 * steps

            assertEquals(steps, level(xp - 1))
            assertEquals(steps + 1, level(xp))
        }
    }

    @Test
    fun `하루 45분이면 마지막 아이콘의 음표를 다 모으는 데 800일이 걸린다`() {
        assertEquals(80, level(45 * 800 - 1))
        assertEquals(81, level(45 * 800))
    }

    @Test
    fun `진행률은 지금 레벨 구간 안에서 센다`() {
        // 7레벨은 480부터 595 전까지다.
        val progress = LevelCalculator.progress(526)

        assertEquals(7, progress.level)
        assertEquals(595, progress.nextLevelXp)
        assertEquals(69, progress.remainingXp)
        assertEquals(0.4f, progress.fraction, 0.0001f)
        assertEquals(0f, LevelCalculator.progress(480).fraction, 0f)
    }

    @Test
    fun `음표가 3개까지 쌓이면 다음 아이콘이 된다`() {
        val expected = mapOf(
            1 to (LevelIcon.TRIANGLE to 1),
            2 to (LevelIcon.TRIANGLE to 2),
            3 to (LevelIcon.TRIANGLE to 3),
            4 to (LevelIcon.TAMBOURINE to 1),
            78 to (LevelIcon.HARP to 3),
            79 to (LevelIcon.ORCHESTRA to 1),
            81 to (LevelIcon.ORCHESTRA to 3)
        )

        assertEquals(expected, expected.mapValues { LevelCalculator.icon(it.key) to LevelCalculator.noteCount(it.key) })
    }

    @Test
    fun `마지막 아이콘 뒤로는 레벨만 오르고 아이콘은 그대로다`() {
        assertEquals(82, level(5 * 81 * 81 + 50 * 81))
        assertEquals(LevelIcon.ORCHESTRA, LevelCalculator.icon(82))
        assertEquals(3, LevelCalculator.noteCount(82))
        assertEquals(3, LevelCalculator.noteCount(200))
    }
}
