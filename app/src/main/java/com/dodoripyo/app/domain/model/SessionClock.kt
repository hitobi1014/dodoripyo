package com.dodoripyo.app.domain.model

enum class SessionPhase { PRACTICING, RESTING, PAUSED }

/**
 * 진행 중 세션의 시간 상태. 타이머를 더하지 않고 저장한 시각으로 계산하므로 앱이 죽었다 살아나도 맞는다.
 * 모든 시각은 epoch 밀리초이며, 상태 전환은 새 값을 돌려준다.
 */
data class SessionClock(
    val startedAt: Long,
    val itemStartedAt: Long,
    val currentIndex: Int = 0,
    val pausedAt: Long? = null,
    val pausedTotalMs: Long = 0,
    val restEndsAt: Long? = null,
    val setTimerSetId: String? = null,
    val setTimerEndsAt: Long? = null
) {
    /** 일시정지 중에는 시간이 멈춘 시각에 머문다. */
    private fun effective(now: Long): Long = pausedAt ?: now

    fun phase(now: Long): SessionPhase = when {
        pausedAt != null -> SessionPhase.PAUSED
        restEndsAt != null && now < restEndsAt -> SessionPhase.RESTING
        else -> SessionPhase.PRACTICING
    }

    /** 일시정지를 뺀 연습 시간. */
    fun elapsedMs(now: Long): Long = (effective(now) - startedAt - pausedTotalMs).coerceAtLeast(0)

    /** 현재 항목이 된 뒤의 시간. 휴식은 포함하고 일시정지는 뺀다(Q28). */
    fun itemElapsedMs(now: Long): Long = (effective(now) - itemStartedAt).coerceAtLeast(0)

    fun restRemainingMs(now: Long): Long = restEndsAt?.let { (it - effective(now)).coerceAtLeast(0) } ?: 0

    fun pause(now: Long): SessionClock = if (pausedAt != null) this else copy(pausedAt = now)

    /** 멈춘 만큼 항목 시작과 휴식 끝을 뒤로 민다. */
    fun resume(now: Long): SessionClock {
        val since = pausedAt ?: return this
        val paused = (now - since).coerceAtLeast(0)
        return copy(
            pausedAt = null,
            pausedTotalMs = pausedTotalMs + paused,
            itemStartedAt = itemStartedAt + paused,
            restEndsAt = restEndsAt?.plus(paused),
            setTimerEndsAt = setTimerEndsAt?.plus(paused)
        )
    }

    fun startRest(now: Long, seconds: Int): SessionClock =
        copy(restEndsAt = if (seconds > 0) effective(now) + seconds * 1000L else null)

    fun endRest(): SessionClock = copy(restEndsAt = null)

    /** 쉬는 중일 때만 [seconds]만큼 늘린다. */
    fun extendRest(now: Long, seconds: Int): SessionClock {
        val end = restEndsAt ?: return this
        return if (end > effective(now)) copy(restEndsAt = end + seconds * 1000L) else this
    }

    /**
     * [index] 항목으로 넘어간다. 두 번째 값은 지금 항목에 더할 초이며,
     * 1초가 안 되는 나머지는 다음 항목으로 넘겨 합이 줄지 않게 한다. 휴식과 세트 타이머는 끝낸다.
     * 세트 타이머의 남은 시간은 옮기기 전에 [setTimerRemainingMs]로 읽어 세트에 남긴다.
     */
    fun moveTo(index: Int, now: Long): Pair<SessionClock, Int> {
        if (index == currentIndex) return this to 0
        val spent = itemElapsedMs(now)
        val next = cancelSetTimer()
            .copy(currentIndex = index, itemStartedAt = effective(now) - spent % 1000, restEndsAt = null)
        return next to (spent / 1000).toInt()
    }

    /** 첫 항목이 생겼을 때처럼 지금부터 항목 시간을 잰다. */
    fun restartItem(now: Long): SessionClock = copy(itemStartedAt = effective(now))

    /**
     * 시간형 세트의 타이머를 켠다. 쉬고 있었으면 휴식을 끝낸다.
     * [remainingMs]가 있으면 [seconds] 대신 멈췄던 남은 시간부터 이어 간다.
     */
    fun startSetTimer(setId: String, now: Long, seconds: Int, remainingMs: Long? = null): SessionClock = copy(
        setTimerSetId = setId,
        setTimerEndsAt = effective(now) + (remainingMs ?: (seconds * 1000L)),
        restEndsAt = null
    )

    fun cancelSetTimer(): SessionClock = copy(setTimerSetId = null, setTimerEndsAt = null)

    fun setTimerRemainingMs(now: Long): Long = setTimerEndsAt?.let { (it - effective(now)).coerceAtLeast(0) } ?: 0

    fun isSetTimerDone(now: Long): Boolean = setTimerEndsAt != null && effective(now) >= setTimerEndsAt
}
