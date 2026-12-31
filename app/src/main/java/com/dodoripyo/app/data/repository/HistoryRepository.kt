package com.dodoripyo.app.data.repository

import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.SessionSource
import com.dodoripyo.app.domain.model.ChapterRef
import com.dodoripyo.app.domain.model.DoneSet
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
        combine(
            database.setLogDao().observeDone(),
            database.itemNoteDao().observeWrittenInSessions(),
            ::Pair
        ),
        // 보관한 항목도 이름을 보여 줘야 한다.
        database.practiceItemDao().observeAll(),
        database.bookDao().observeAllChapters()
    ) { sessions, rows, (sets, notes), items, chapters ->
        val itemsById = items.associateBy { it.id }
        val chaptersById = chapters.associateBy { it.id }
        val setsByRow = sets.groupBy { it.sessionItemId }
        val notesByRow = notes.groupBy { it.sessionItemId }
        val rowsBySession = rows.groupBy { it.sessionId }
        sessions.map { session ->
            PracticeRecord(
                id = session.id,
                instrumentId = session.instrumentId,
                startedAt = session.startedAt,
                activeSeconds = session.activeSeconds,
                routineCompleted = session.routineCompleted,
                memo = session.memo,
                routineId = session.routineId,
                isManual = session.source == SessionSource.MANUAL,
                items = rowsBySession[session.id].orEmpty().mapNotNull { row ->
                    val item = itemsById[row.itemId] ?: return@mapNotNull null
                    val done = setsByRow[row.id].orEmpty()
                    val chapterOf = { id: String? -> chaptersById[id]?.let { ChapterRef(it.number, it.name) } }
                    PracticedItem(
                        itemId = item.id,
                        name = item.name,
                        type = ItemType.valueOf(item.type.name),
                        xpPerRep = item.xpPerRep,
                        activeSeconds = row.activeSeconds,
                        sets = done.map { DoneSet(it.actual, it.bpm, chapterOf(it.chapterId ?: row.chapterId)) },
                        // 연습 중에 항목을 바꿨으면 바꾸기 전 항목의 메모는 뺀다.
                        notes = notesByRow[row.id].orEmpty().filter { it.itemId == item.id }.map { it.body },
                        chapter = chapterOf(row.chapterId)
                    )
                }
            )
        }
    }

    fun observeRoutineName(routineId: String): Flow<String?> = database.routineDao().observeName(routineId)

    /** 빈 메모는 없는 것으로 저장한다. */
    suspend fun updateMemo(sessionId: String, memo: String, now: Long) =
        database.practiceSessionDao().updateMemo(sessionId, memo.trim().ifEmpty { null }, now)

    suspend fun delete(sessionId: String) = database.practiceSessionDao().deleteDone(sessionId)
}
