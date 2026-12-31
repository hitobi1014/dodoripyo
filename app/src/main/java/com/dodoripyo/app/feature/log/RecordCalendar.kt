package com.dodoripyo.app.feature.log

import androidx.compose.foundation.layout.size
import com.dodoripyo.app.core.designsystem.instrumentColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** 악기 하나를 연습한 시간. 색은 저장된 값 그대로다. */
data class InstrumentMinutes(val instrumentId: String, val name: String, val color: Int, val minutes: Int)

/** 한 달 치 달력. [weeks]의 첫 칸은 일요일이고, 이 달이 아닌 칸은 null이다. */
data class RecordMonth(
    val month: YearMonth,
    val weeks: List<List<LocalDate?>>,
    /** 연습한 날만 담는다. 악기는 오래 연습한 순서다. */
    val days: Map<LocalDate, List<InstrumentMinutes>>,
    /** 이 달의 악기별 합계. 거르기와 상관없이 모두 담는다. */
    val totals: List<InstrumentMinutes>
) {
    val practicedDays: Int get() = days.size

    val minutes: Int get() = days.values.sumOf { day -> day.sumOf { it.minutes } }
}

/** [records]에서 [month]의 달력을 만든다. [instrumentId]를 주면 날짜 칸에는 그 악기만 담는다. */
fun recordMonth(month: YearMonth, records: List<RecordSummary>, instrumentId: String?): RecordMonth {
    val inMonth = records.filter { YearMonth.from(it.date) == month }
    return RecordMonth(
        month = month,
        weeks = weeksOf(month),
        days = inMonth.filter { instrumentId == null || it.instrumentId == instrumentId }
            .groupBy { it.date }
            .mapValues { (_, day) -> byInstrument(day) },
        totals = byInstrument(inMonth)
    )
}

/**
 * [month]를 열었을 때 고를 날. 이번 달이면 오늘, 지난 달이면 마지막으로 연습한 날이다.
 * 연습한 날이 없으면 고르지 않는다.
 */
fun dayToSelect(month: YearMonth, today: LocalDate, practicedDates: Collection<LocalDate>): LocalDate? =
    if (YearMonth.from(today) == month) today else practicedDates.filter { YearMonth.from(it) == month }.maxOrNull()

private fun weeksOf(month: YearMonth): List<List<LocalDate?>> {
    val daysPerWeek = DayOfWeek.entries.size
    val blanks = month.atDay(1).dayOfWeek.value % daysPerWeek
    val cells = List(blanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return cells.chunked(daysPerWeek) { week -> week + List(daysPerWeek - week.size) { null } }
}

// 초 단위로 더한 뒤 분으로 바꾸면 카드에 적힌 분의 합과 어긋나므로 분끼리 더한다.
private fun byInstrument(records: List<RecordSummary>): List<InstrumentMinutes> = records
    .groupBy { it.instrumentId }
    .map { (id, list) ->
        InstrumentMinutes(id, list[0].instrumentName, list[0].instrumentColor, list.sumOf { it.minutes })
    }
    .sortedByDescending { it.minutes }
