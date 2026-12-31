package com.dodoripyo.app.domain.progress

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrchestraCalculatorTest {
    private fun orchestra(vararg sessions: SessionRecord) = OrchestraCalculator(SEOUL).orchestra(sessions.toList())

    private fun day(date: Int, minutes: Int) = session("2026-03-%02dT08:00".format(date), minutes)

    private fun Orchestra.metOn(icon: LevelIcon) = seats.single { it.icon == icon }.metOn

    @Test
    fun `악기 26종이 악기군마다 정한 수만큼 앉는다`() {
        val counts = orchestra().seats.groupingBy { it.icon.family }.eachCount()

        assertEquals(
            mapOf(
                InstrumentFamily.PERCUSSION to 9,
                InstrumentFamily.BRASS to 5,
                InstrumentFamily.WOODWIND to 5,
                InstrumentFamily.STRINGS to 5,
                InstrumentFamily.KEYBOARD_AND_BATON to 2
            ),
            counts
        )
    }

    @Test
    fun `기록이 없으면 트라이앵글만 있고 만난 날은 모른다`() {
        val orchestra = orchestra()

        assertEquals(1, orchestra.metCount)
        assertTrue(orchestra.seats.first().isMet)
        assertNull(orchestra.metOn(LevelIcon.TRIANGLE))
        assertEquals(LevelIcon.TAMBOURINE, orchestra.next?.icon)
        assertEquals(4, orchestra.next?.level)
    }

    @Test
    fun `레벨에 닿은 세션의 날이 처음 만난 날이다`() {
        // 4레벨은 195 XP부터다. 순서가 섞여 있어도 시작한 때로 센다.
        val orchestra = orchestra(day(9, 60), day(5, 190), day(7, 5))

        assertEquals(LocalDate.of(2026, 3, 5), orchestra.metOn(LevelIcon.TRIANGLE))
        assertEquals(LocalDate.of(2026, 3, 7), orchestra.metOn(LevelIcon.TAMBOURINE))
        assertNull(orchestra.metOn(LevelIcon.CASTANETS))
        assertEquals(2, orchestra.metCount)
    }

    @Test
    fun `루틴 보너스도 만나는 데 들어간다`() {
        val session = session("2026-03-05T08:00", minutes = 185, routineCompleted = true)

        assertEquals(2, orchestra(session).metCount)
    }

    @Test
    fun `한 세션으로 여러 악기를 만나면 모두 같은 날이다`() {
        // 7레벨은 480 XP부터다.
        val orchestra = orchestra(day(5, 480))

        assertEquals(3, orchestra.metCount)
        assertEquals(LocalDate.of(2026, 3, 5), orchestra.metOn(LevelIcon.TAMBOURINE))
        assertEquals(LocalDate.of(2026, 3, 5), orchestra.metOn(LevelIcon.CASTANETS))
    }

    @Test
    fun `모두 모여도 합주는 79레벨에 열린다`() {
        fun xpOf(level: Int) = (level - 1) * (level - 1) * 5 + (level - 1) * 50
        val gathered = orchestra(day(5, xpOf(79) - 1))
        val playing = orchestra(day(5, xpOf(79) - 1), day(6, 1))

        assertEquals(26, gathered.metCount)
        assertNull(gathered.next)
        assertFalse(gathered.concert.isMet)
        assertEquals(79, gathered.concert.level)
        assertTrue(playing.concert.isMet)
        assertEquals(LocalDate.of(2026, 3, 6), playing.concert.metOn)
    }

    @Test
    fun `자리의 레벨에서 그 아이콘이 처음 나온다`() {
        orchestra().seats.drop(1).forEach {
            assertEquals(it.icon, LevelCalculator.icon(it.level))
            assertFalse(it.icon == LevelCalculator.icon(it.level - 1))
        }
    }
}
