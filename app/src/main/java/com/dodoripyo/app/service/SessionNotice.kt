package com.dodoripyo.app.service

import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionPhase

/** 휴식이 끝난 지 이보다 오래됐으면 뒤늦게 울리지 않는다. */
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
    if (clock.pausedAt != null || now - end >= LATE_ALERT_MS) return null
    return (end - now).coerceAtLeast(0)
}

fun isRestAlertOnTime(endsAt: Long, now: Long): Boolean = now - endsAt < LATE_ALERT_MS
