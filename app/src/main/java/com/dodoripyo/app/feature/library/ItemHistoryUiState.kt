package com.dodoripyo.app.feature.library

import androidx.compose.foundation.lazy.items
import com.dodoripyo.app.domain.model.ChapterRef
import com.dodoripyo.app.domain.model.DoneSet
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeRecord
import java.time.LocalDate

/** 한 세션에서 이 항목을 연습한 것. */
data class ItemHistoryEntry(
    val sessionId: String,
    val date: LocalDate,
    val instrumentName: String,
    val sets: List<DoneSet>,
    val seconds: Int,
    /** 가장 빠르게 한 세트의 BPM. */
    val maxBpm: Int?,
    /** BPM이 있는 바로 전 기록과의 차이. */
    val bpmChange: Int?,
    /** 완료 값 합. 횟수형은 회수, 시간형은 초다. */
    val total: Int,
    /** 교재 항목이면 그때 연습한 챕터. */
    val chapters: List<ChapterRef> = emptyList()
)

data class ItemHistoryUiState(
    val isLoading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val itemName: String = "",
    val type: ItemType = ItemType.REPS,
    /** 최신순. */
    val entries: List<ItemHistoryEntry> = emptyList()
)

/** [records]는 최신순이다. 같은 세션에 두 번 담은 항목은 하나로 합친다. */
fun itemHistory(
    records: List<PracticeRecord>,
    itemId: String,
    instrumentNames: Map<String, String>,
    dateOf: (PracticeRecord) -> LocalDate
): List<ItemHistoryEntry> {
    val entries = records.mapNotNull { record ->
        val rows = record.items.filter { it.itemId == itemId && it.isPracticed }
        if (rows.isEmpty()) return@mapNotNull null
        val sets = rows.flatMap { it.sets }
        ItemHistoryEntry(
            sessionId = record.id,
            date = dateOf(record),
            instrumentName = instrumentNames[record.instrumentId].orEmpty(),
            sets = sets,
            seconds = rows.sumOf { it.activeSeconds },
            maxBpm = sets.mapNotNull { it.bpm }.maxOrNull(),
            bpmChange = null,
            total = sets.sumOf { it.actual },
            chapters = rows.flatMap { it.chapters }.distinct()
        )
    }
    return entries.mapIndexed { index, entry ->
        val previous = entries.drop(index + 1).firstNotNullOfOrNull { it.maxBpm }
        val current = entry.maxBpm
        entry.copy(bpmChange = if (current != null && previous != null) current - previous else null)
    }
}
