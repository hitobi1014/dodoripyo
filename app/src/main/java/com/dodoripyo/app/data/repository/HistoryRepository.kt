package com.dodoripyo.app.data.repository

import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.model.PracticedItem
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** 끝낸 연습 기록. 성장 값은 저장하지 않고 이 기록에서 계산한다. */
class HistoryRepository @Inject constructor(private val database: AppDatabase) {
    /** 최근 것부터. */
    fun observeRecords(): Flow<List<PracticeRecord>> = combine(
        database.practiceSessionDao().observeDone(),
        database.sessionItemDao().observeDone(),
        database.setLogDao().observeDone(),
        // 보관한 항목도 이름을 보여 줘야 한다.
        database.practiceItemDao().observeAll()
    ) { sessions, rows, sets, items ->
        val itemsById = items.associateBy { it.id }
        val setsByRow = sets.groupBy { it.sessionItemId }
        val rowsBySession = rows.groupBy { it.sessionId }
        sessions.map { session ->
            PracticeRecord(
                id = session.id,
                instrumentId = session.instrumentId,
                startedAt = session.startedAt,
                activeSeconds = session.activeSeconds,
                routineCompleted = session.routineCompleted,
                memo = session.memo,
                items = rowsBySession[session.id].orEmpty().mapNotNull { row ->
                    val item = itemsById[row.itemId] ?: return@mapNotNull null
                    val done = setsByRow[row.id].orEmpty()
                    PracticedItem(
                        name = item.name,
                        type = ItemType.valueOf(item.type.name),
                        xpPerRep = item.xpPerRep,
                        activeSeconds = row.activeSeconds,
                        doneSetCount = done.size,
                        completedReps = done.sumOf { it.actual }
                    )
                }
            )
        }
    }
}
