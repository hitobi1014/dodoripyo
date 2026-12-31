package com.dodoripyo.app.domain.model

/** 메트로놈 탭의 연습 보조. 곡별이 아닌 앱 공통 설정이다. 연습 화면은 [trainer]만 항목마다 따로 둔다. */
data class PracticeAids(
    val countInBars: Int = 0,
    val trainer: TempoTrainer = TempoTrainer(),
    /** 구간별 템포가 끝나면 처음부터 반복할지. */
    val loopSections: Boolean = true
) {
    fun coerced() = copy(countInBars = countInBars.coerceIn(0, MAX_COUNT_IN_BARS), trainer = trainer.coerced())

    companion object {
        const val MAX_COUNT_IN_BARS = 2
    }
}

/** 점진적 템포 올리기. [everyBars]마디마다 [step]씩 올리고 [targetBpm]에서 멈춘다. */
data class TempoTrainer(
    val isOn: Boolean = false,
    val startBpm: Int = 80,
    val targetBpm: Int = 120,
    val step: Int = 4,
    val everyBars: Int = 4
) {
    /** [bars]마디를 마친 뒤의 BPM. 오디오 스레드에서도 부르므로 할당하지 않는다. */
    fun bpmAfter(bars: Int): Int = (startBpm + step * (bars / everyBars)).coerceAtMost(targetBpm)

    /** 지금 BPM에서 올리기 시작하게 맞춘다. 목표가 그보다 높지 않으면 [DEFAULT_RISE]만큼 올려 둔다. */
    fun startingAt(bpm: Int): TempoTrainer =
        copy(startBpm = bpm, targetBpm = if (targetBpm > bpm) targetBpm else bpm + DEFAULT_RISE).coerced()

    /** 범위를 맞춘다. 목표는 시작보다 낮을 수 없다. */
    fun coerced(): TempoTrainer {
        val start = startBpm.coerceIn(MetronomeSettings.MIN_BPM, MetronomeSettings.MAX_BPM)
        return copy(
            startBpm = start,
            targetBpm = targetBpm.coerceIn(start, MetronomeSettings.MAX_BPM),
            step = step.coerceIn(1, MAX_STEP),
            everyBars = everyBars.coerceIn(1, MAX_EVERY_BARS)
        )
    }

    companion object {
        const val MAX_STEP = 20
        const val DEFAULT_RISE = 20
        const val MAX_EVERY_BARS = 32
    }
}
