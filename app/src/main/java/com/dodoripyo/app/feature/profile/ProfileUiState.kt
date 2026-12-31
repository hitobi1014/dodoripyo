package com.dodoripyo.app.feature.profile

import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.progress.Achievement
import com.dodoripyo.app.domain.progress.AchievementType
import com.dodoripyo.app.domain.progress.LevelCalculator
import com.dodoripyo.app.domain.progress.LevelIcon
import com.dodoripyo.app.domain.progress.LevelProgress
import com.dodoripyo.app.domain.progress.XpCalculator
import com.dodoripyo.app.domain.progress.toSessionRecord

/** 업적 종류 하나. [count]는 얻은 수이고 곡 업적만 2 이상이 된다. */
data class Badge(val type: AchievementType, val count: Int)

/** 악기 하나와 누적 연습 분. */
data class InstrumentPractice(val instrument: Instrument, val minutes: Int)

data class ProfileUiState(
    val isLoading: Boolean = true,
    val level: LevelProgress = LevelCalculator.progress(0),
    /** 내 오케스트라에 모인 악기와 전체 자리 수. */
    val metCount: Int = 0,
    val seatCount: Int = 0,
    val totalMinutes: Int = 0,
    val sessionCount: Int = 0,
    val instruments: List<InstrumentPractice> = emptyList(),
    val defaultInstrumentId: String? = null,
    val badges: List<Badge> = emptyList()
)

/** 기록에서 성장 값을 계산해 화면 상태를 만든다. */
fun profileUiState(
    records: List<PracticeRecord>,
    instruments: List<Instrument>,
    defaultId: String?,
    achievements: List<Achievement>
): ProfileUiState {
    val sessions = records.map { it.toSessionRecord() }
    val level = LevelCalculator.progress(XpCalculator.totalXp(sessions))
    val seats = LevelIcon.entries.filter { it.family != null }
    return ProfileUiState(
        isLoading = false,
        level = level,
        metCount = seats.count { LevelCalculator.firstLevel(it) <= level.level },
        seatCount = seats.size,
        // 세션마다 남는 초를 버리지 않게 더한 뒤에 분으로 바꾼다.
        totalMinutes = records.sumOf { it.activeSeconds } / 60,
        sessionCount = records.size,
        instruments = instruments.map { instrument ->
            val seconds = records.filter { it.instrumentId == instrument.id }.sumOf { it.activeSeconds }
            InstrumentPractice(instrument, seconds / 60)
        },
        // 정해 둔 것이 없으면 기록 탭처럼 첫 악기를 기본으로 본다.
        defaultInstrumentId = defaultId ?: instruments.firstOrNull()?.id,
        badges = AchievementType.entries.map { type -> Badge(type, achievements.count { it.type == type }) }
    )
}
