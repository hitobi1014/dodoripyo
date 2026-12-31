package com.dodoripyo.app.domain.progress

import java.time.LocalDate
import java.time.ZoneId

/** 오케스트라의 자리 하나. */
data class OrchestraSeat(
    val icon: LevelIcon,
    /** 이 악기를 만나는 전체 레벨. */
    val level: Int,
    val isMet: Boolean,
    /** 처음 만난 날. 아직이거나, 기록이 없어 날짜를 모르면 null이다. */
    val metOn: LocalDate?
)

data class Orchestra(
    val seats: List<OrchestraSeat>,
    /** 모두 모인 뒤에 열리는 합주. */
    val concert: OrchestraSeat
) {
    val metCount: Int get() = seats.count { it.isMet }

    /** 다음에 만날 악기. 모두 모였으면 null이다. */
    val next: OrchestraSeat? get() = seats.firstOrNull { !it.isMet }
}

/** 연습 기록에서 지금까지 만난 악기와 처음 만난 날을 계산한다. 저장하지 않으므로 기록을 지우면 함께 되돌아간다. */
class OrchestraCalculator(private val zone: ZoneId) {
    fun orchestra(sessions: List<SessionRecord>): Orchestra {
        val metOn = mutableMapOf<LevelIcon, LocalDate>()
        var xp = 0
        sessions.sortedBy { it.startedAt }.forEach { session ->
            xp += XpCalculator.sessionXp(session.activeSeconds, session.routineCompleted)
            // 긴 세션 하나로 여러 악기를 한꺼번에 만날 수 있다.
            val reached = LevelCalculator.icon(LevelCalculator.progress(xp).level)
            LevelIcon.entries.take(reached.ordinal + 1).forEach { metOn.putIfAbsent(it, session.date(zone)) }
        }
        val current = LevelCalculator.icon(LevelCalculator.progress(xp).level)

        fun seat(icon: LevelIcon) =
            OrchestraSeat(icon, LevelCalculator.firstLevel(icon), icon.ordinal <= current.ordinal, metOn[icon])
        return Orchestra(LevelIcon.entries.filter { it.family != null }.map(::seat), seat(LevelIcon.ORCHESTRA))
    }
}
