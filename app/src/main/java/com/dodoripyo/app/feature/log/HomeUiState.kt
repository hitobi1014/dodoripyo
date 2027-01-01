package com.dodoripyo.app.feature.log

import androidx.compose.foundation.layout.size
import com.dodoripyo.app.core.designsystem.color
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.model.Routine
import com.dodoripyo.app.domain.progress.CharacterCalculator
import com.dodoripyo.app.domain.progress.GrassCalculator
import com.dodoripyo.app.domain.progress.GrassDay
import com.dodoripyo.app.domain.progress.HomeCharacter
import com.dodoripyo.app.domain.progress.LevelIcon
import com.dodoripyo.app.domain.progress.StreakCalculator
import com.dodoripyo.app.domain.progress.toSessionRecord
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

private const val RECENT_COUNT = 3

/** 잔디는 이번 주를 포함해 이만큼의 주를 보여 준다. */
private const val GRASS_WEEKS = 53

/** 목록에 보여 주는 연습 한 건. */
data class RecordSummary(
    val id: String,
    val date: LocalDate,
    val instrumentName: String,
    val minutes: Int,
    val itemNames: List<String>,
    val isManual: Boolean = false,
    val instrumentId: String = "",
    val instrumentColor: Int = 0
)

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
    /** 맨 위의 레벨 캐릭터. 기록이 없으면 null이다. */
    val character: HomeCharacter? = null,
    val streak: Int = 0,
    val grass: List<GrassDay> = emptyList(),
    /** 잔디에 적용한 악기. null이면 전체. */
    val grassInstrumentId: String? = null,
    val recent: List<RecordSummary> = emptyList(),
    /** 모든 악기를 합친 오늘. */
    val todayGrass: GrassDay? = null,
    /** 저장하고 처음 왔을 때만 있다. 화면이 보여 준 뒤에는 사라진다. */
    val celebration: HomeCelebration? = null
) {
    val seen: HomeSeen?
        get() = todayGrass?.let { HomeSeen(today, it.minutes, it.level, streak) }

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
    val homeIcon: LevelIcon? = null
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
        character = sessions.takeIf { it.isNotEmpty() }
            ?.let { CharacterCalculator(clock).character(it, data.streakMinMinutes, data.homeIcon) },
        streak = StreakCalculator(clock).streak(sessions, data.streakMinMinutes),
        grass = GrassCalculator(clock).days(sessions, dayCount, filter),
        grassInstrumentId = filter,
        todayGrass = GrassCalculator(clock).days(sessions, 1).last(),
        recent = summaries(data.records.take(RECENT_COUNT), data.instruments + data.archivedInstruments, clock)
    )
}

fun summaries(records: List<PracticeRecord>, instruments: List<Instrument>, clock: Clock): List<RecordSummary> {
    val byId = instruments.associateBy { it.id }
    return records.map { record ->
        val instrument = byId[record.instrumentId]
        RecordSummary(
            id = record.id,
            date = record.date(clock),
            instrumentName = instrument?.name.orEmpty(),
            minutes = record.activeSeconds / 60,
            itemNames = record.items.filter { it.isPracticed }.map { it.name },
            isManual = record.isManual,
            instrumentId = record.instrumentId,
            instrumentColor = instrument?.color ?: 0
        )
    }
}

fun PracticeRecord.date(clock: Clock): LocalDate = Instant.ofEpochMilli(startedAt).atZone(clock.zone).toLocalDate()

sealed interface HomeEffect {
    data object OpenSession : HomeEffect
}
