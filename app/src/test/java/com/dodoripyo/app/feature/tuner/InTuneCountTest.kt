package com.dodoripyo.app.feature.tuner

import app.cash.turbine.test
import com.dodoripyo.app.core.audio.Note
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class InTuneCountTest {
    private fun a(cents: Double) = Note(step = 5, isSharp = false, octave = 4, cents = cents)
    private val e = Note(step = 2, isSharp = false, octave = 4, cents = 0.0)

    /** 음마다 머문 시간(ms)대로 흘려보내고 센 횟수를 모은다. */
    private suspend fun counts(vararg held: Pair<Note?, Long>): List<Int> = flow {
        held.forEach { (note, ms) ->
            emit(note)
            delay(ms)
        }
    }.inTuneCounts().toList()

    @Test
    fun `0_5초 동안 맞아야 한 번 센다`() = runTest {
        assertEquals(listOf(0), counts(a(3.0) to 400, a(20.0) to 100))
        assertEquals(listOf(0, 1), counts(a(3.0) to 300, a(-4.0) to 300, a(2.0) to 2_000))
    }

    @Test
    fun `벗어났다 다시 맞거나 다른 음이 맞으면 또 센다`() = runTest {
        assertEquals(listOf(0, 1, 2), counts(a(0.0) to 600, a(20.0) to 50, a(0.0) to 600))
        assertEquals(listOf(0, 1, 2), counts(a(0.0) to 600, e to 600))
        assertEquals(listOf(0, 1, 2), counts(a(0.0) to 600, null to 50, a(0.0) to 600))
    }

    @Test
    fun `같은 값이 이어져 새 신호가 없어도 센다`() = runTest {
        flow {
            emit(a(0.0))
            delay(10_000)
        }.inTuneCounts().test {
            assertEquals(0, awaitItem())
            assertEquals(1, awaitItem())
            awaitComplete()
        }
    }
}
