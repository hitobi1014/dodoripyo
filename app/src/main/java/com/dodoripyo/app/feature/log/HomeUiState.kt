package com.dodoripyo.app.feature.log

import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.model.Routine
import com.dodoripyo.app.domain.progress.Achievement
import com.dodoripyo.app.domain.progress.AchievementType
import com.dodoripyo.app.domain.progress.GrassCalculator
import com.dodoripyo.app.domain.progress.GrassDay
import com.dodoripyo.app.domain.progress.LevelCalculator
import com.dodoripyo.app.domain.progress.LevelProgress
import com.dodoripyo.app.domain.progress.StreakCalculator
import com.dodoripyo.app.domain.progress.XpCalculator
import com.dodoripyo.app.domain.progress.toSessionRecord
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

private const val RECENT_COUNT = 3

/** 잔디는 이번 주를 포함해 이만큼의 주를 보여 준다. */
private const val GRASS_WEEKS = 53

/** 업적 종류 하나. [count]는 얻은 수이고 곡 업적만 2 이상이 된다. */
data class Badge(val type: AchievementType, val count: Int)

data class InstrumentGrowth(val instrument: Instrument, val progress: LevelProgress)

/** 목록에 보여 주는 연습 한 건. */
data class RecordSummary(
    val id: String,
    val date: LocalDate,
    val instrumentName: String,
    val minutes: Int,
    val items: List<RecordItem>,
    val memo: String?
)

data class RecordItem(val name: String, val setCount: Int, val minutes: Int)

data class HomeUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val instruments: List<Instrument> = emptyList(),
    /** 선택기에서 직접 고른 악기. */
    val pickedId: String? = null,
    val defaultId: String? = null,
    val routines: List<Routine> = emptyList(),
    val hasActiveSession: Boolean = false,
    val hasRecords: Boolean = false,
    val level: LevelProgress = LevelCalculator.progress(0),
    val streak: Int = 0,
    val grass: List<GrassDay> = emptyList(),
    /** 잔디에 적용한 악기. null이면 전체. */
    val grassInstrumentId: String? = null,
    val growth: List<InstrumentGrowth> = emptyList(),
    val recent: List<RecordSummary> = emptyList(),
    val badges: List<Badge> = emptyList()
) {
    val selectedId: String?
        get() = pickedId?.takeIf { id -> instruments.any { it.id == id } }
            ?: defaultId
            ?: instruments.firstOrNull()?.id

    fun instrumentFor(routine: Routine): String? = pickedId
        ?: routine.instrumentId?.takeIf { id -> instruments.any { it.id == id } }
        ?: selectedId
}

/** DB에서 읽은 것. */
data class HomeData(
    val records: List<PracticeRecord>,
    val instruments: List<Instrument>,
    val archivedInstruments: List<Instrument>,
    val defaultId: String?,
    val routines: List<Routine>,
    val hasActiveSession: Boolean,
    val streakMinMinutes: Int,
    val achievements: List<Achievement> = emptyList()
)

/** 기록에서 성장 값을 계산해 화면 상태를 만든다. */
fun homeUiState(data: HomeData, pickedId: String?, grassInstrumentId: String?, clock: Clock): HomeUiState {
    val sessions = data.records.map { it.toSessionRecord() }
    val today = LocalDate.now(clock)
    // 첫 칸이 일요일이 되게 이번 주의 지난 날수를 더한다.
    val dayCount = (GRASS_WEEKS - 1) * DayOfWeek.entries.size + today.dayOfWeek.value % DayOfWeek.entries.size + 1
    val filter = grassInstrumentId?.takeIf { id -> data.instruments.any { it.id == id } }
    return HomeUiState(
        isLoading = false,
        today = today,
        instruments = data.instruments,
        pickedId = pickedId,
        defaultId = data.defaultId,
        routines = data.routines,
        hasActiveSession = data.hasActiveSession,
        hasRecords = data.records.isNotEmpty(),
        level = LevelCalculator.progress(XpCalculator.totalXp(sessions)),
        streak = StreakCalculator(clock).streak(sessions, data.streakMinMinutes),
        grass = GrassCalculator(clock).days(sessions, dayCount, filter),
        grassInstrumentId = filter,
        growth = data.instruments.map {
            InstrumentGrowth(it, LevelCalculator.progress(XpCalculator.instrumentXp(sessions, it.id)))
        },
        recent = summaries(data.records.take(RECENT_COUNT), data.instruments + data.archivedInstruments, clock),
        badges = AchievementType.entries.map { type -> Badge(type, data.achievements.count { it.type == type }) }
    )
}

fun summaries(records: List<PracticeRecord>, instruments: List<Instrument>, clock: Clock): List<RecordSummary> {
    val names = instruments.associate { it.id to it.name }
    return records.map { record ->
        RecordSummary(
            id = record.id,
            date = record.date(clock),
            instrumentName = names[record.instrumentId].orEmpty(),
            minutes = record.activeSeconds / 60,
            items = record.items.filter { it.isPracticed }
                .map { RecordItem(it.name, it.doneSetCount, it.activeSeconds / 60) },
            memo = record.memo
        )
    }
}

fun PracticeRecord.date(clock: Clock): LocalDate = Instant.ofEpochMilli(startedAt).atZone(clock.zone).toLocalDate()

sealed interface HomeEffect {
    data object OpenSession : HomeEffect
}
