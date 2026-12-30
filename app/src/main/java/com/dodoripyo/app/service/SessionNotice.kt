package com.dodoripyo.app.service

import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionPhase

/** 휴식이나 세트 타이머가 끝난 지 이보다 오래됐으면 뒤늦게 울리지 않는다. */
private const val LATE_ALERT_MS = 3_000L

/** 알림에 보여 줄 값. 시각은 알림의 크로노미터가 그대로 쓰는 epoch 밀리초다. */
data class SessionNotice(
    val isPaused: Boolean,
    /** 경과 시간을 세는 기준 시각(지금 - 연습 시간). */
    val elapsedBase: Long,
    val elapsedMs: Long,
    /** 휴식 중일 때만 끝나는 시각. */
    val restEndsAt: Long?
)

fun sessionNotice(clock: SessionClock, now: Long): SessionNotice {
    val elapsed = clock.elapsedMs(now)
    return SessionNotice(
        isPaused = clock.pausedAt != null,
        elapsedBase = now - elapsed,
        elapsedMs = elapsed,
        restEndsAt = clock.restEndsAt.takeIf { clock.phase(now) == SessionPhase.RESTING }
    )
}

/** 휴식 끝을 알리기까지 기다릴 시간. 알릴 것이 없으면 null. */
fun restAlertDelay(clock: SessionClock, now: Long): Long? {
    val end = clock.restEndsAt ?: return null
    return if (clock.pausedAt != null) null else alertDelay(end, now)
}

/** 세트 타이머가 끝나는 시각. 타이머가 없거나 일시정지 중이면 null. */
fun setTimerAlertAt(clock: SessionClock): Long? = clock.setTimerEndsAt.takeIf { clock.pausedAt == null }

/** [endsAt]까지 기다릴 시간. 너무 늦었으면 null. */
fun alertDelay(endsAt: Long, now: Long): Long? =
    if (isAlertOnTime(endsAt, now)) (endsAt - now).coerceAtLeast(0) else null

fun isAlertOnTime(endsAt: Long, now: Long): Boolean = now - endsAt < LATE_ALERT_MS
