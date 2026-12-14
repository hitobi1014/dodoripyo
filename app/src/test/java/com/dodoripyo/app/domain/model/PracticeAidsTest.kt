package com.dodoripyo.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PracticeAidsTest {
    @Test
    fun `마친 마디에 따라 BPM이 오른다`() {
        val trainer = TempoTrainer(startBpm = 80, targetBpm = 90, step = 4, everyBars = 4)

        assertEquals(listOf(80, 80, 84, 88, 90, 90), listOf(0, 3, 4, 8, 12, 100).map(trainer::bpmAfter))
    }

    @Test
    fun `목표는 시작보다 낮을 수 없고 범위를 벗어난 값은 맞춘다`() {
        val aids = PracticeAids(9, TempoTrainer(startBpm = 200, targetBpm = 100, step = 0, everyBars = 99)).coerced()

        assertEquals(PracticeAids(2, TempoTrainer(startBpm = 200, targetBpm = 200, step = 1, everyBars = 32)), aids)
    }
}
