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

    @Test
    fun `지금 BPM에서 시작하고 목표가 낮으면 20을 올려 잡는다`() {
        val trainer = TempoTrainer(startBpm = 80, targetBpm = 120)

        assertEquals(100 to 120, trainer.startingAt(100).let { it.startBpm to it.targetBpm })
        assertEquals(130 to 150, trainer.startingAt(130).let { it.startBpm to it.targetBpm })
        // 가장 빠른 속도를 넘지 않는다.
        assertEquals(295 to 300, trainer.startingAt(295).let { it.startBpm to it.targetBpm })
    }
}
