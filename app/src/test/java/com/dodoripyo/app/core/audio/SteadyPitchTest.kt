package com.dodoripyo.app.core.audio

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SteadyPitchTest {
    private val a = 69
    private val e = 64

    /** 음마다 머문 시간(ms)대로 46ms마다 흘려보내고, 화면이 바뀐 때와 그때의 음을 모은다. 흐려진 음은 음수다. */
    private suspend fun TestScope.shown(vararg held: Pair<Int?, Long>, clicks: List<Long> = emptyList()) =
        mutableListOf<Pair<Long, Int?>>().also { result ->
            val mask = ClickMask()
            val start = currentTime
            val pending = ArrayDeque(clicks)
            flow {
                held.forEach { (midi, ms) ->
                    var left = ms
                    while (left > 0) {
                        while (pending.isNotEmpty() && pending.first() <= currentTime - start) {
                            mask.onClick(start + pending.removeFirst())
                        }
                        // 실제 소리처럼 센트가 계속 조금씩 다르다.
                        emit(midi?.let { SteadyPitch(440.0, Note(it, cents = left / 100.0)) })
                        val step = minOf(left, HOP_MS)
                        delay(step)
                        left -= step
                    }
                }
                delay(5_000)
            }.steady(mask) { currentTime }.collect { pitch ->
                val midi = pitch?.let { if (it.isFading) -it.note.midi else it.note.midi }
                if (result.lastOrNull()?.second != midi || result.isEmpty()) result += (currentTime - start) to midi
            }
        }

    @Test
    fun `새 음은 0_15초 이어져야 나온다`() = runTest {
        val result = shown(a to 460)

        assertEquals(listOf(null, a), result.take(2).map { it.second })
        assertEquals(184L, result[1].first)
    }

    @Test
    fun `스쳐 지나간 음은 나오지 않는다`() = runTest {
        assertEquals(listOf(null, a, -a, null), shown(a to 460, e to 92, a to 460, null to 46).map { it.second })
        assertEquals(listOf(null, a, e, -e, null), shown(a to 460, e to 460, null to 46).map { it.second })
    }

    @Test
    fun `소리가 끝나면 1초 동안 흐리게 남았다가 사라진다`() = runTest {
        val result = shown(a to 460, null to 46)

        assertEquals(listOf(460L to -a, 506L - 46 + PITCH_LINGER_MS to null), result.takeLast(2))
    }

    @Test
    fun `값이 같아 새 신호가 없어도 기다린 음이 나온다`() = runTest {
        val notes = mutableListOf<Int?>()
        flow<SteadyPitch?> {
            emit(SteadyPitch(440.0, Note(a, 0.0)))
            delay(10_000)
        }.steady { currentTime }.collect { notes += it?.note?.midi }

        assertEquals(listOf(null, a), notes)
    }

    @Test
    fun `클릭이 울리는 동안 튄 음과 끊김은 건너뛴다`() = runTest {
        // 60BPM. 클릭마다 180ms 동안 다른 음이나 끊김으로 들린다.
        val noisy = arrayOf<Pair<Int?, Long>>(a to 460, e to 138, a to 460, null to 138, a to 460, null to 46)

        val result = shown(*noisy, clicks = listOf(460, 1_058))

        assertEquals(listOf(null, a, -a, null), result.map { it.second })
    }

    @Test
    fun `클릭이 울리는 동안에 끝난 소리도 흐려진다`() = runTest {
        val result = shown(a to 460, null to 46, clicks = listOf(460))

        assertEquals(460 + CLICK_MASK_MS, result.first { it.second == -a }.first)
    }

    @Test
    fun `클릭이 촘촘하면 첫 클릭만 가려 새 음을 놓치지 않는다`() {
        val mask = ClickMask()
        mask.onClick(1_000)
        assertEquals(CLICK_MASK_MS, mask.remainingMs(1_000))

        mask.onClick(1_200)
        assertEquals(0L, mask.remainingMs(1_200))

        mask.onClick(1_600)
        assertEquals(CLICK_MASK_MS, mask.remainingMs(1_600))
    }

    private companion object {
        /** 튜너 엔진이 새 값을 내는 간격. */
        const val HOP_MS = 46L
    }
}
