package com.dodoripyo.app.navigation

import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.SessionPhase
import com.dodoripyo.app.feature.session.remainingSeconds

/** 하단 메뉴 위 '이어서 하기' 바에 보일 값. */
data class SessionBarUiState(
    /** 지금 항목 이름. 아직 항목을 고르지 않았으면 null. */
    val itemName: String?,
    val phase: SessionPhase,
    /** 휴식 중이면 남은 시간, 아니면 연습한 시간. */
    val seconds: Int
)

fun sessionBarUiState(session: ActiveSession, now: Long): SessionBarUiState {
    val phase = session.clock.phase(now)
    return SessionBarUiState(
        itemName = session.entries.getOrNull(session.clock.currentIndex)?.name,
        phase = phase,
        seconds = if (phase == SessionPhase.RESTING) {
            remainingSeconds(session.clock.restRemainingMs(now))
        } else {
            (session.elapsedMs(now) / 1000).toInt()
        }
    )
}
