package com.dodoripyo.app.data.repository

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.room.withTransaction
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.ActiveSessionStateEntity
import com.dodoripyo.app.core.database.entity.CategoryKind
import com.dodoripyo.app.core.database.entity.ClickSound as EntityClickSound
import com.dodoripyo.app.core.database.entity.PracticeItemEntity
import com.dodoripyo.app.core.database.entity.PracticeSessionEntity
import com.dodoripyo.app.core.database.entity.RoutineItemEntity
import com.dodoripyo.app.core.database.entity.SessionItemEntity
import com.dodoripyo.app.core.database.entity.SessionSource
import com.dodoripyo.app.core.database.entity.SessionStatus
import com.dodoripyo.app.core.database.entity.SetLogEntity
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.BookChapter
import com.dodoripyo.app.domain.model.ChapterRef
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.ManualEntry
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.MetronomeSource
import com.dodoripyo.app.domain.model.PreviousRecord
import com.dodoripyo.app.domain.model.RecentRecord
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.RoutineEntry
import com.dodoripyo.app.domain.model.RoutineReview
import com.dodoripyo.app.domain.model.SavedMetronome
import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionSet
import com.dodoripyo.app.domain.model.decodeAccents
import com.dodoripyo.app.domain.model.encodeAccents
import com.dodoripyo.app.domain.model.isRoutineCompleted
import com.dodoripyo.app.domain.model.updatedRoutineEntries
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

private const val MILLIS_PER_SECOND = 1000L
private const val RECENT_RECORD_LIMIT = 5

/**
 * 진행 중 세션. 한 번에 하나만 있으며 모든 변경을 바로 DB에 쓴다.
 * [now]는 테스트에서 시각을 정하려고 받는다.
 */
class SessionRepository @Inject constructor(private val database: AppDatabase, private val time: Clock) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeActive(): Flow<ActiveSession?> = database.practiceSessionDao().observeInProgress()
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(null) else observeSession(id) }

    private fun observeSession(id: String): Flow<ActiveSession?> = combine(
        database.practiceSessionDao().observeById(id),
        database.activeSessionStateDao().observe(),
        database.sessionItemDao().observeBySession(id),
        database.setLogDao().observeBySession(id),
        // 보관한 항목과 카테고리도 이름을 보여 줘야 한다.
        combine(
            database.practiceItemDao().observeAll(),
            database.itemCategoryDao().observeActive(),
            database.itemCategoryDao().observeArchived(),
            database.bookDao().observeAllChapters()
        ) { items, active, archived, chapters -> Triple(items, active + archived, chapters) }
    ) { session, state, rows, sets, (items, categories, chapters) ->
        if (session == null || session.status != SessionStatus.IN_PROGRESS || state?.sessionId != id) {
            return@combine null
        }
        val itemsById = items.associateBy { it.id }
        val categoriesById = categories.associateBy { it.id }
        val chaptersById = chapters.associateBy { it.id }
        val chaptersBySection = chapters.filter { it.archivedAt == null }.groupBy { it.bookId to it.sectionId }
        val setsByRow = sets.groupBy { it.sessionItemId }
        ActiveSession(
            id = id,
            instrumentId = session.instrumentId,
            routineId = session.routineId,
            clock = state.toClock(session.startedAt),
            memo = session.memo,
            entries = rows.mapNotNull { row ->
                val item = itemsById[row.itemId] ?: return@mapNotNull null
                val category = categoriesById[item.categoryId]
                SessionEntry(
                    id = row.id,
                    itemId = item.id,
                    name = item.name,
                    type = ItemType.valueOf(item.type.name),
                    restSeconds = row.restSeconds,
                    activeSeconds = row.activeSeconds,
                    sets = setsByRow[row.id].orEmpty().map { set ->
                        val chapter = chaptersById[set.chapterId ?: row.chapterId]
                        SessionSet(
                            id = set.id,
                            target = set.target,
                            actual = set.actual,
                            isDone = set.doneAt != null,
                            bpm = set.bpm,
                            timerRemainingMs = set.timerRemainingMs,
                            chapterId = chapter?.id,
                            chapter = chapter?.let { ChapterRef(it.number, it.name) }
                        )
                    },
                    categoryName = category?.name.orEmpty(),
                    isSongCategory = category?.kind == CategoryKind.SONG,
                    itemMemo = item.memo,
                    memo = row.memo,
                    bookChapters = item.bookId?.let { chaptersBySection[it to item.sectionId] }.orEmpty()
                        .map { BookChapter(it.id, it.number, it.name, it.doneAt) }
                )
            }
        )
    }

    /**
     * 세션을 시작하고 id를 돌려준다. 이미 진행 중이면 새로 만들지 않고 그 id를 돌려준다.
     * [routineId]가 있으면 루틴의 항목과 목표를 복사하고, 없으면 빈 세션이다.
     */
    suspend fun start(instrumentId: String, routineId: String? = null, now: Long = time.millis()): String =
        database.withTransaction {
            database.practiceSessionDao().findInProgress()?.let { return@withTransaction it.id }
            val id = UUID.randomUUID().toString()
            database.practiceSessionDao().insert(
                PracticeSessionEntity(
                    id = id,
                    instrumentId = instrumentId,
                    routineId = routineId,
                    startedAt = now,
                    endedAt = null,
                    activeSeconds = 0,
                    status = SessionStatus.IN_PROGRESS,
                    source = SessionSource.LIVE,
                    routineCompleted = false,
                    memo = null,
                    updatedAt = now
                )
            )
            if (routineId != null) copyRoutine(routineId, id, now)
            database.activeSessionStateDao().upsert(state(id, SessionClock(now, now), now))
            id
        }

    private suspend fun copyRoutine(routineId: String, sessionId: String, now: Long) {
        database.routineItemDao().observeByRoutine(routineId).first()
            .mapNotNull { row ->
                val item = database.practiceItemDao().observeById(row.itemId).first()
                if (item == null || item.archivedAt != null) null else row to item
            }
            .forEachIndexed { index, (row, item) ->
                insertEntry(sessionId, index, item, row.targets, row.restSeconds, now)
            }
    }

    /**
     * 교재 항목을 시작할 때 고를 번호. 지난번에 연습한 번호 중 완료하지 않은 것이고,
     * 없으면 완료하지 않은 첫 번호다. 모두 완료했거나 번호가 없으면 비어 있다.
     */
    private suspend fun startChapterIds(item: PracticeItemEntity): List<String> {
        val bookId = item.bookId ?: return emptyList()
        val open = database.bookDao().getActiveChapters(bookId, item.sectionId).filter { it.doneAt == null }
        val row = database.sessionItemDao().findLastPracticed(item.id)
        val last = row?.let { database.setLogDao().getDone(it.id) }.orEmpty()
            .mapNotNull { it.chapterId ?: row?.chapterId }.toSet()
        return open.filter { it.id in last }.ifEmpty { open.take(1) }.map { it.id }
    }

    /** 고른 번호마다 [targets]만큼 세트를 만든다. 번호가 없으면 한 묶음만 만든다. */
    private suspend fun insertSets(rowId: String, chapterIds: List<String>, targets: List<Int>, now: Long) {
        chapterIds.ifEmpty { listOf(null) }.flatMap { chapterId -> targets.map { chapterId to it } }
            .forEachIndexed { setIndex, (chapterId, target) ->
                database.setLogDao().insert(newSet(rowId, setIndex, target, chapterId, now))
            }
    }

    private fun newSet(rowId: String, index: Int, target: Int, chapterId: String?, now: Long) = SetLogEntity(
        id = UUID.randomUUID().toString(),
        sessionItemId = rowId,
        setIndex = index,
        target = target,
        actual = target,
        bpm = null,
        doneAt = null,
        updatedAt = now,
        chapterId = chapterId
    )

    private suspend fun insertEntry(
        sessionId: String,
        index: Int,
        item: PracticeItemEntity,
        targets: List<Int>,
        restSeconds: Int,
        now: Long
    ) {
        val rowId = UUID.randomUUID().toString()
        val chapterIds = startChapterIds(item)
        database.sessionItemDao().insert(
            SessionItemEntity(
                id = rowId,
                sessionId = sessionId,
                itemId = item.id,
                sortOrder = index,
                activeSeconds = 0,
                metroBpm = null,
                metroBeats = null,
                metroSubdivision = null,
                memo = null,
                restSeconds = restSeconds,
                updatedAt = now,
                chapterId = chapterIds.firstOrNull()
            )
        )
        insertSets(rowId, chapterIds, targets, now)
    }

    /**
     * 항목을 맨 뒤에 더한다. 목표와 휴식은 항목의 기본값이다.
     * 첫 항목이면 지금을 연습 시작으로 다시 잡는다. 항목을 고르기 전의 시간은 연습이 아니다.
     */
    suspend fun addItem(itemId: String, now: Long = time.millis()) = change(now) { sessionId, clock ->
        val item = database.practiceItemDao().observeById(itemId).first() ?: return@change clock
        val count = database.sessionItemDao().getBySession(sessionId).size
        insertEntry(sessionId, count, item, item.defaultTargets, item.restSeconds, now)
        if (count > 0) return@change clock
        // 일시정지 중이면 멈춘 시각에서 시작해, 다시 시작했을 때 0부터 센다.
        val startedAt = clock.pausedAt ?: now
        database.practiceSessionDao().findInProgress()?.let {
            database.practiceSessionDao().update(it.copy(startedAt = startedAt, updatedAt = now))
        }
        clock.copy(startedAt = startedAt, pausedTotalMs = 0).restartItem(now)
    }

    /** [index] 번째 항목을 현재 항목으로 만든다. */
    suspend fun moveTo(index: Int, now: Long = time.millis()) = change(now) { sessionId, clock ->
        move(sessionId, clock, index, now)
    }

    /** 세트를 체크하거나 되돌린다. 체크하면 그 항목에 남은 세트가 있을 때 휴식을 시작한다. */
    suspend fun setDone(setId: String, isDone: Boolean, now: Long = time.millis(), bpm: Int? = null) =
        change(now) { sessionId, clock ->
            val index = itemIndexOf(sessionId, setId) ?: return@change clock
            val moved = move(sessionId, clock, index, now)
            val next = if (moved.setTimerSetId == setId) moved.cancelSetTimer() else moved
            if (isDone) {
                check(sessionId, next, setId, now, bpm)
            } else {
                updateSet(sessionId, setId) {
                    it.copy(doneAt = null, bpm = null, updatedAt = now, timerRemainingMs = null)
                }
                next.endRest()
            }
        }

    /** 시간형 세트의 타이머를 켠다. 다른 항목에 다녀오느라 멈춘 세트면 남은 시간부터 잇는다. 끝나면 [completeSetTimer]나 다음 조작 때 체크된다. */
    suspend fun startSetTimer(setId: String, now: Long = time.millis()) = change(now) { sessionId, clock ->
        val index = itemIndexOf(sessionId, setId) ?: return@change clock
        val set = database.setLogDao().getBySession(sessionId).first { it.id == setId }
        updateSet(sessionId, setId) { it.copy(timerRemainingMs = null, updatedAt = now) }
        move(sessionId, clock, index, now).startSetTimer(setId, now, set.target, set.timerRemainingMs)
    }

    suspend fun cancelSetTimer(now: Long = time.millis()) = change(now) { _, clock -> clock.cancelSetTimer() }

    /** 시간이 다 된 타이머의 세트를 체크한다. 아직이면 아무것도 바꾸지 않는다. */
    suspend fun completeSetTimer(now: Long = time.millis(), bpm: Int? = null) = change(now, bpm) { _, clock -> clock }

    /**
     * 교재 항목에서 연습할 번호를 바꾼다. 새 번호에는 지금 첫 번호와 같은 목표의 세트를 만든다.
     * 뺀 번호의 안 끝낸 세트는 지우고, 끝낸 세트는 기록이라 남긴다.
     */
    suspend fun setChapters(sessionItemId: String, chapterIds: Set<String>, now: Long = time.millis()) =
        change(now) { sessionId, clock ->
            val row = database.sessionItemDao().getBySession(sessionId)
                .firstOrNull { it.id == sessionItemId } ?: return@change clock
            val item = database.practiceItemDao().observeById(row.itemId).first() ?: return@change clock
            val bookId = item.bookId ?: return@change clock
            val picked = database.bookDao().getActiveChapters(bookId, item.sectionId).filter { it.id in chapterIds }
            if (picked.isEmpty()) return@change clock

            val dao = database.setLogDao()
            val sets = dao.getBySession(sessionId).filter { it.sessionItemId == row.id }
            val byChapter = sets.groupBy { it.chapterId ?: row.chapterId }
            val targets = byChapter.values.firstOrNull()?.map { it.target } ?: item.defaultTargets
            val pickedIds = picked.map { it.id }.toSet()
            val (kept, removed) = sets.partition {
                it.doneAt != null || (it.chapterId ?: row.chapterId) in pickedIds
            }
            removed.forEach { dao.deleteById(it.id) }

            // 번호 순서로 다시 센다. 뺀 번호의 끝낸 세트도 제 번호 자리에 둔다.
            val numbers = database.bookDao().getChapters(bookId).associate { it.id to it.number }
            val added = picked.filter { it.id !in byChapter }.flatMap { chapter ->
                targets.map { newSet(row.id, 0, it, chapter.id, now) }
            }
            added.forEach { dao.insert(it) }
            val ordered = (kept.map { it.copy(chapterId = it.chapterId ?: row.chapterId) } + added)
                .sortedBy { numbers[it.chapterId] ?: 0 }
            dao.updateAll(ordered.mapIndexed { index, set -> set.copy(setIndex = index, updatedAt = now) })
            database.sessionItemDao().update(row.copy(chapterId = picked.first().id, updatedAt = now))
            if (removed.any { it.id == clock.setTimerSetId }) clock.cancelSetTimer() else clock
        }

    /** 항목의 마지막에 세트를 더한다. 목표는 마지막 세트를 따른다. [chapterId]가 있으면 그 번호의 마지막에 더한다. */
    suspend fun addSet(sessionItemId: String, now: Long = time.millis(), chapterId: String? = null) =
        change(now) { sessionId, clock ->
            val row = database.sessionItemDao().getBySession(sessionId)
                .firstOrNull { it.id == sessionItemId } ?: return@change clock
            val sets = database.setLogDao().getBySession(sessionId).filter { it.sessionItemId == row.id }
            val last = sets.lastOrNull { chapterId == null || (it.chapterId ?: row.chapterId) == chapterId }
            val target = last?.target
                ?: database.practiceItemDao().observeById(row.itemId).first()?.defaultTargets?.lastOrNull()
                ?: 1
            val index = (last?.setIndex ?: sets.maxOfOrNull { it.setIndex } ?: -1) + 1
            val later = sets.filter { it.setIndex >= index }
            database.setLogDao().updateAll(later.map { it.copy(setIndex = it.setIndex + 1, updatedAt = now) })
            database.setLogDao().insert(newSet(row.id, index, target, chapterId ?: last?.chapterId, now))
            clock
        }

    suspend fun removeSet(setId: String, now: Long = time.millis()) = change(now) { _, clock ->
        database.setLogDao().deleteById(setId)
        if (clock.setTimerSetId == setId) clock.cancelSetTimer() else clock
    }

    /** 횟수형 세트의 실제 회수를 고친다. 체크 상태는 그대로다. */
    suspend fun setActual(setId: String, actual: Int, now: Long = time.millis()) = change(now) { sessionId, clock ->
        updateSet(sessionId, setId) { it.copy(actual = actual.coerceAtLeast(1), updatedAt = now) }
        clock
    }

    suspend fun setMemo(sessionItemId: String, memo: String, now: Long = time.millis()) =
        change(now) { sessionId, clock ->
            database.sessionItemDao().getBySession(sessionId).firstOrNull { it.id == sessionItemId }?.let {
                database.sessionItemDao().update(it.copy(memo = memo.trim().ifEmpty { null }, updatedAt = now))
            }
            clock
        }

    /** 항목의 마지막 세트를 지운다. 끝낸 세트도 지운다. [chapterId]가 있으면 그 번호의 마지막 세트다. */
    suspend fun removeLastSet(sessionItemId: String, now: Long = time.millis(), chapterId: String? = null) =
        change(now) { sessionId, clock ->
            val last = setsOf(sessionId, sessionItemId, chapterId).maxByOrNull { it.setIndex } ?: return@change clock
            database.setLogDao().deleteById(last.id)
            if (clock.setTimerSetId == last.id) clock.cancelSetTimer() else clock
        }

    // 항목의 세트. [chapterId]가 있으면 그 번호의 세트만.
    private suspend fun setsOf(sessionId: String, sessionItemId: String, chapterId: String?): List<SetLogEntity> {
        val row = database.sessionItemDao().getBySession(sessionId).firstOrNull { it.id == sessionItemId }
            ?: return emptyList()
        return database.setLogDao().getBySession(sessionId).filter {
            it.sessionItemId == row.id && (chapterId == null || (it.chapterId ?: row.chapterId) == chapterId)
        }
    }

    /**
     * 세트의 값을 고친다. 아직 안 끝낸 세트는 목표와 실제를 함께, 끝낸 세트는 실제만 고친다.
     * 타이머가 도는 세트의 목표를 고치면 끝나는 시각도, 멈춘 세트면 남은 시간도 그만큼 옮긴다.
     */
    suspend fun setValue(setId: String, value: Int, now: Long = time.millis()) = change(now) { sessionId, clock ->
        val set = database.setLogDao().getBySession(sessionId).firstOrNull { it.id == setId } ?: return@change clock
        val amount = value.coerceAtLeast(1)
        val edited = if (set.doneAt == null) set.copy(target = amount, actual = amount) else set.copy(actual = amount)
        // 줄인 목표를 이미 넘겼으면 새 목표로 처음부터 센다.
        val remaining = set.timerRemainingMs?.plus((edited.target - set.target) * MILLIS_PER_SECOND)?.takeIf { it > 0 }
        database.setLogDao().update(edited.copy(updatedAt = now, timerRemainingMs = remaining))
        val endsAt = clock.setTimerEndsAt
        if (clock.setTimerSetId == setId && endsAt != null) {
            clock.copy(setTimerEndsAt = endsAt + (amount - set.target) * MILLIS_PER_SECOND)
        } else {
            clock
        }
    }

    /** 항목(이나 그 안의 [chapterId] 번호)의 안 끝낸 세트를 모두 끝낸 것으로 체크하고 휴식도 끝낸다. */
    suspend fun completeAll(
        sessionItemId: String,
        now: Long = time.millis(),
        bpm: Int? = null,
        chapterId: String? = null
    ) = change(now) { sessionId, clock ->
        val index = database.sessionItemDao().getBySession(sessionId).indexOfFirst { it.id == sessionItemId }
        if (index < 0) return@change clock
        val pending = setsOf(sessionId, sessionItemId, chapterId).filter { it.doneAt == null }
        pending.forEach {
            database.setLogDao()
                .update(it.copy(doneAt = now, bpm = bpm, updatedAt = now, timerRemainingMs = null))
        }
        val moved = move(sessionId, clock, index, now)
        if (pending.isEmpty()) moved else moved.cancelSetTimer().endRest()
    }

    /** 항목을 세션에서 뺀다. 그 항목의 세트와 시간도 함께 사라진다. */
    suspend fun removeItem(sessionItemId: String, now: Long = time.millis()) = change(now) { sessionId, clock ->
        val rows = database.sessionItemDao().getBySession(sessionId)
        val index = rows.indexOfFirst { it.id == sessionItemId }
        if (index < 0) return@change clock
        database.sessionItemDao().deleteById(sessionItemId)
        rows.drop(index + 1).forEach {
            database.sessionItemDao().update(it.copy(sortOrder = it.sortOrder - 1, updatedAt = now))
        }
        when {
            index < clock.currentIndex -> clock.copy(currentIndex = clock.currentIndex - 1)

            index > clock.currentIndex -> clock

            // 보던 항목을 지우면 그 자리에 온 항목(없으면 마지막 항목)을 새로 시작한다.
            else -> clock.cancelSetTimer().endRest()
                .copy(currentIndex = index.coerceAtMost(rows.size - 2).coerceAtLeast(0))
                .restartItem(now)
        }
    }

    /** 항목을 같은 자리의 다른 항목으로 바꾼다. 세트, 메모, 쓴 시간은 새 항목으로 다시 시작한다. */
    suspend fun replaceItem(sessionItemId: String, newItemId: String, now: Long = time.millis()) =
        change(now) { sessionId, clock ->
            val rows = database.sessionItemDao().getBySession(sessionId)
            val index = rows.indexOfFirst { it.id == sessionItemId }
            val row = rows.getOrNull(index) ?: return@change clock
            val item = database.practiceItemDao().observeById(newItemId).first() ?: return@change clock
            if (row.itemId == newItemId) return@change clock
            database.setLogDao().getBySession(sessionId).filter { it.sessionItemId == row.id }
                .forEach { database.setLogDao().deleteById(it.id) }
            val chapterIds = startChapterIds(item)
            database.sessionItemDao().update(
                row.copy(
                    itemId = item.id,
                    activeSeconds = 0,
                    metroBpm = null,
                    metroBeats = null,
                    metroSubdivision = null,
                    memo = null,
                    restSeconds = item.restSeconds,
                    updatedAt = now,
                    chapterId = chapterIds.firstOrNull()
                )
            )
            insertSets(row.id, chapterIds, item.defaultTargets, now)
            if (index == clock.currentIndex) clock.cancelSetTimer().endRest().restartItem(now) else clock
        }

    /** 항목 순서를 [sessionItemIds] 순서로 바꾼다. 현재 항목은 그대로 따라간다. */
    suspend fun reorder(sessionItemIds: List<String>, now: Long = time.millis()) = change(now) { sessionId, clock ->
        val rows = database.sessionItemDao().getBySession(sessionId)
        if (rows.map { it.id }.toSet() != sessionItemIds.toSet()) return@change clock
        sessionItemIds.forEachIndexed { index, id ->
            val row = rows.first { it.id == id }
            if (row.sortOrder != index) {
                database.sessionItemDao().update(row.copy(sortOrder = index, updatedAt = now))
            }
        }
        val currentId = rows.getOrNull(clock.currentIndex)?.id
        clock.copy(currentIndex = sessionItemIds.indexOf(currentId).coerceAtLeast(0))
    }

    suspend fun pause(now: Long = time.millis()) = change(now) { _, clock -> clock.pause(now) }

    suspend fun resume(now: Long = time.millis()) = change(now) { _, clock -> clock.resume(now) }

    suspend fun endRest(now: Long = time.millis()) = change(now) { _, clock -> clock.endRest() }

    suspend fun extendRest(seconds: Int, now: Long = time.millis()) =
        change(now) { _, clock -> clock.extendRest(now, seconds) }

    suspend fun setBpm(setId: String, bpm: Int?, now: Long = time.millis()) = change(now) { sessionId, clock ->
        updateSet(sessionId, setId) { it.copy(bpm = bpm, updatedAt = now) }
        clock
    }

    /** 현재 세션의 칸과 그 항목에 남은 메트로놈 설정. */
    suspend fun metronomeSource(sessionItemId: String): MetronomeSource? {
        val session = database.practiceSessionDao().findInProgress() ?: return null
        val row = database.sessionItemDao().getBySession(session.id).firstOrNull { it.id == sessionItemId }
            ?: return null
        val item = database.practiceItemDao().observeById(row.itemId).first() ?: return null
        return MetronomeSource(
            songId = item.songId,
            inSession = saved(row.metroBpm, row.metroBeats, row.metroSubdivision, null)
                ?.withRhythm(row.metroBeatUnit, row.metroRhythm, row.metroAccents),
            last = saved(item.lastBpm, item.lastBeats, item.lastSubdivision, item.lastSound)
                ?.withRhythm(item.lastBeatUnit, item.lastRhythm, item.lastAccents)
        )
    }

    /** 쓴 설정을 세션 칸과 항목의 마지막 값에 남긴다. */
    suspend fun saveMetronome(sessionItemId: String, settings: MetronomeSettings, now: Long = time.millis()) =
        database.withTransaction {
            val session = database.practiceSessionDao().findInProgress() ?: return@withTransaction
            val row = database.sessionItemDao().getBySession(session.id).firstOrNull { it.id == sessionItemId }
                ?: return@withTransaction
            database.sessionItemDao().update(
                row.copy(
                    metroBpm = settings.bpm,
                    metroBeats = settings.beatsPerBar,
                    metroSubdivision = settings.subdivision,
                    metroBeatUnit = settings.beatUnit,
                    metroRhythm = settings.rhythm.name,
                    metroAccents = encodeAccents(settings.resolvedAccents()),
                    updatedAt = now
                )
            )
            val item = database.practiceItemDao().observeById(row.itemId).first() ?: return@withTransaction
            database.practiceItemDao().update(
                item.copy(
                    lastBpm = settings.bpm,
                    lastBeats = settings.beatsPerBar,
                    lastSubdivision = settings.subdivision,
                    lastBeatUnit = settings.beatUnit,
                    lastRhythm = settings.rhythm.name,
                    lastAccents = encodeAccents(settings.resolvedAccents()),
                    lastSound = EntityClickSound.valueOf(settings.sound.name),
                    updatedAt = now
                )
            )
        }

    /** [itemId]를 끝난 세션에서 연습한 날의 기록. 최근 것부터 [limit]개. [chapterId]가 있으면 그 번호의 세트만. */
    suspend fun recentRecords(
        itemId: String,
        chapterId: String? = null,
        limit: Int = RECENT_RECORD_LIMIT
    ): List<RecentRecord> = database.sessionItemDao().findRecentPracticed(itemId, limit, chapterId).map { row ->
        val sets = database.setLogDao().getDone(row.sessionItemId)
            .filter { chapterId == null || (it.chapterId ?: row.chapterId) == chapterId }
        RecentRecord(row.startedAt, sets.map { it.actual })
    }

    /** 끝난 세션 중 [itemId]를 가장 최근에 연습한 기록. */
    suspend fun previousRecord(itemId: String): PreviousRecord? {
        val row = database.sessionItemDao().findLastPracticed(itemId) ?: return null
        val sets = database.setLogDao().getDone(row.id)
        val numbers = sets.mapNotNull { it.chapterId ?: row.chapterId }.distinct()
            .mapNotNull { database.bookDao().getChapter(it)?.number }
        return PreviousRecord(sets.map { it.actual }, sets.mapNotNull { it.bpm }.lastOrNull(), row.memo, numbers)
    }

    private fun saved(bpm: Int?, beats: Int?, subdivision: Int?, sound: EntityClickSound?): SavedMetronome? {
        if (bpm == null || beats == null || subdivision == null) return null
        return SavedMetronome(bpm, beats, subdivision, sound?.let { ClickSound.valueOf(it.name) })
    }

    // 이름이 비어 있는 예전 기록은 세분박 수로 읽는다.
    private fun SavedMetronome.withRhythm(beatUnit: Int?, rhythm: String?, accents: String?) = copy(
        beatUnit = beatUnit,
        rhythm = rhythm?.let { Rhythm.of(it, subdivision) },
        accents = decodeAccents(accents)
    )

    suspend fun setSessionMemo(memo: String, now: Long = time.millis()) = database.withTransaction {
        val session = database.practiceSessionDao().findInProgress() ?: return@withTransaction
        database.practiceSessionDao().update(session.copy(memo = memo.trim().ifEmpty { null }, updatedAt = now))
    }

    /** 진행 중 세션의 루틴 완주 여부와 루틴에 반영할 변경. 루틴으로 시작하지 않았으면 null. */
    suspend fun routineReview(): RoutineReview? = database.withTransaction {
        val session = database.practiceSessionDao().findInProgress() ?: return@withTransaction null
        val routineId = session.routineId ?: return@withTransaction null
        review(session.id, routineId)
    }

    /** 끝난 연습을 바로 넣는다. 진행 중 세션은 건드리지 않는다. */
    suspend fun addManual(entry: ManualEntry, now: Long = time.millis()) = database.withTransaction {
        val sessionId = UUID.randomUUID().toString()
        database.practiceSessionDao().insert(
            PracticeSessionEntity(
                id = sessionId,
                instrumentId = entry.instrumentId,
                routineId = null,
                startedAt = entry.startedAt,
                endedAt = entry.startedAt + entry.minutes * 60_000L,
                activeSeconds = entry.minutes * 60,
                status = SessionStatus.DONE,
                source = SessionSource.MANUAL,
                routineCompleted = false,
                memo = entry.memo.trim().ifEmpty { null },
                updatedAt = now
            )
        )
        entry.items.forEachIndexed { index, item ->
            val rowId = UUID.randomUUID().toString()
            database.sessionItemDao().insert(
                SessionItemEntity(
                    id = rowId,
                    sessionId = sessionId,
                    itemId = item.itemId,
                    sortOrder = index,
                    activeSeconds = item.activeSeconds,
                    metroBpm = null,
                    metroBeats = null,
                    metroSubdivision = null,
                    memo = null,
                    updatedAt = now
                )
            )
            item.sets.forEachIndexed { setIndex, set ->
                database.setLogDao().insert(
                    SetLogEntity(
                        id = UUID.randomUUID().toString(),
                        sessionItemId = rowId,
                        setIndex = setIndex,
                        target = set.actual,
                        actual = set.actual,
                        bpm = set.bpm,
                        doneAt = entry.startedAt,
                        updatedAt = now
                    )
                )
            }
        }
    }

    /**
     * 미완료 세트를 지우고(Q20) 세션을 완료한다. [applyToRoutine]이면 바꾼 항목과 세트를 루틴에도 남긴다.
     */
    suspend fun finish(now: Long = time.millis(), memo: String? = null, applyToRoutine: Boolean = false) =
        database.withTransaction {
            val session = database.practiceSessionDao().findInProgress() ?: return@withTransaction
            val saved = database.activeSessionStateDao().get()?.toClock(session.startedAt) ?: return@withTransaction
            val clock = completeExpiredTimer(session.id, saved, now)
            addSeconds(session.id, clock.currentIndex, (clock.itemElapsedMs(now) / 1000).toInt(), now)
            // 미완료 세트를 지우기 전의 구성으로 판단한다.
            val review = session.routineId?.let { review(session.id, it) }
            if (applyToRoutine) {
                session.routineId?.let { id -> review?.updatedEntries?.let { updateRoutine(id, it, now) } }
            }
            database.setLogDao().deleteUncompletedBySession(session.id)
            database.practiceSessionDao().update(
                session.copy(
                    endedAt = now,
                    activeSeconds = (clock.elapsedMs(now) / 1000).toInt(),
                    status = SessionStatus.DONE,
                    routineCompleted = review?.isCompleted == true,
                    memo = memo?.trim()?.ifEmpty { null } ?: session.memo.takeIf { memo == null },
                    updatedAt = now
                )
            )
            database.activeSessionStateDao().clear()
        }

    /** 기록을 남기지 않고 진행 중인 세션을 지운다. 항목과 세트는 함께 지워진다. */
    suspend fun discard() = database.withTransaction {
        val session = database.practiceSessionDao().findInProgress() ?: return@withTransaction
        database.activeSessionStateDao().clear()
        database.practiceSessionDao().deleteById(session.id)
    }

    private suspend fun review(sessionId: String, routineId: String): RoutineReview? {
        val routine = database.routineDao().observeById(routineId).first() ?: return null
        val routineEntries = database.routineItemDao().observeByRoutine(routineId).first().mapNotNull { row ->
            val item = database.practiceItemDao().observeById(row.itemId).first() ?: return@mapNotNull null
            RoutineEntry(
                id = row.id,
                itemId = item.id,
                name = item.name,
                type = ItemType.valueOf(item.type.name),
                targets = row.targets,
                restSeconds = row.restSeconds,
                isArchivedItem = item.archivedAt != null
            )
        }
        val sets = database.setLogDao().getBySession(sessionId).groupBy { it.sessionItemId }
        val entries = database.sessionItemDao().getBySession(sessionId).mapNotNull { row ->
            val item = database.practiceItemDao().observeById(row.itemId).first() ?: return@mapNotNull null
            SessionEntry(
                id = row.id,
                itemId = item.id,
                name = item.name,
                type = ItemType.valueOf(item.type.name),
                restSeconds = row.restSeconds,
                activeSeconds = row.activeSeconds,
                sets = sets[row.id].orEmpty().map {
                    SessionSet(
                        id = it.id,
                        target = it.target,
                        actual = it.actual,
                        isDone = it.doneAt != null,
                        chapterId = it.chapterId ?: row.chapterId
                    )
                }
            )
        }
        val updated = updatedRoutineEntries(routineEntries, entries) { UUID.randomUUID().toString() }
        return RoutineReview(
            isCompleted = isRoutineCompleted(routineEntries, entries),
            // 보관한 루틴은 고치지 않는다.
            updatedEntries = updated.takeIf { routine.archivedAt == null }
        )
    }

    private suspend fun updateRoutine(routineId: String, entries: List<RoutineEntry>, now: Long) {
        val dao = database.routineItemDao()
        val oldIds = dao.observeByRoutine(routineId).first().map { it.id }.toSet()
        (oldIds - entries.map { it.id }.toSet()).forEach { dao.deleteById(it) }
        entries.forEachIndexed { index, entry ->
            val row = RoutineItemEntity(
                entry.id,
                routineId,
                entry.itemId,
                index,
                entry.targets,
                entry.restSeconds,
                now
            )
            if (entry.id in oldIds) dao.update(row) else dao.insert(row)
        }
        database.routineDao().observeById(routineId).first()?.let {
            database.routineDao().update(it.copy(updatedAt = now))
        }
    }

    private suspend fun completeExpiredTimer(
        sessionId: String,
        clock: SessionClock,
        now: Long,
        bpm: Int? = null
    ): SessionClock {
        val setId = clock.setTimerSetId
        val endsAt = clock.setTimerEndsAt
        if (setId == null || endsAt == null || !clock.isSetTimerDone(now)) return clock
        return check(sessionId, clock.cancelSetTimer(), setId, endsAt, bpm)
    }

    // [at]에 끝낸 것으로 체크하고, 남은 세트가 있으면 그때부터 쉰다.
    private suspend fun check(
        sessionId: String,
        clock: SessionClock,
        setId: String,
        at: Long,
        bpm: Int?
    ): SessionClock {
        val sets = database.setLogDao().getBySession(sessionId)
        val set = sets.firstOrNull { it.id == setId } ?: return clock
        database.setLogDao().update(set.copy(doneAt = at, bpm = bpm, updatedAt = at, timerRemainingMs = null))
        val row = database.sessionItemDao().getBySession(sessionId).first { it.id == set.sessionItemId }
        val hasMore = sets.any { it.sessionItemId == row.id && it.id != setId && it.doneAt == null }
        return if (hasMore) clock.startRest(at, row.restSeconds) else clock.endRest()
    }

    private suspend fun updateSet(sessionId: String, setId: String, change: (SetLogEntity) -> SetLogEntity) {
        val set = database.setLogDao().getBySession(sessionId).firstOrNull { it.id == setId } ?: return
        database.setLogDao().update(change(set))
    }

    private suspend fun itemIndexOf(sessionId: String, setId: String): Int? {
        val set = database.setLogDao().getBySession(sessionId).firstOrNull { it.id == setId } ?: return null
        return database.sessionItemDao().getBySession(sessionId).indexOfFirst { it.id == set.sessionItemId }
            .takeIf { it >= 0 }
    }

    private suspend fun move(sessionId: String, clock: SessionClock, index: Int, now: Long): SessionClock {
        if (index !in database.sessionItemDao().getBySession(sessionId).indices) return clock
        // 돌던 세트 타이머는 남은 시간을 세트에 남겨 두고 멈춘다.
        val timerSetId = clock.setTimerSetId
        if (index != clock.currentIndex && timerSetId != null) {
            val remaining = clock.setTimerRemainingMs(now)
            updateSet(sessionId, timerSetId) { it.copy(timerRemainingMs = remaining, updatedAt = now) }
        }
        val (next, seconds) = clock.moveTo(index, now)
        addSeconds(sessionId, clock.currentIndex, seconds, now)
        return next
    }

    private suspend fun addSeconds(sessionId: String, index: Int, seconds: Int, now: Long) {
        if (seconds <= 0) return
        val row = database.sessionItemDao().getBySession(sessionId).getOrNull(index) ?: return
        database.sessionItemDao().update(row.copy(activeSeconds = row.activeSeconds + seconds, updatedAt = now))
    }

    // 진행 중 세션이 있을 때만 [block]을 실행하고 돌려받은 시간 상태를 함께 저장한다.
    private suspend fun change(
        now: Long,
        timerBpm: Int? = null,
        block: suspend (sessionId: String, clock: SessionClock) -> SessionClock
    ) = database.withTransaction {
        val session = database.practiceSessionDao().findInProgress() ?: return@withTransaction
        val current = database.activeSessionStateDao().get()?.toClock(session.startedAt)
            ?: return@withTransaction
        // 그사이에 끝난 타이머부터 반영한다.
        val clock = completeExpiredTimer(session.id, current, now, timerBpm)
        database.activeSessionStateDao().upsert(state(session.id, block(session.id, clock), now))
    }

    private fun state(sessionId: String, clock: SessionClock, now: Long) = ActiveSessionStateEntity(
        id = ActiveSessionStateEntity.SINGLE_ROW_ID,
        sessionId = sessionId,
        currentItemIndex = clock.currentIndex,
        restEndsAt = clock.restEndsAt,
        pausedAt = clock.pausedAt,
        pausedTotalMs = clock.pausedTotalMs,
        itemStartedAt = clock.itemStartedAt,
        setTimerSetId = clock.setTimerSetId,
        setTimerEndsAt = clock.setTimerEndsAt,
        updatedAt = now
    )

    private fun ActiveSessionStateEntity.toClock(startedAt: Long) = SessionClock(
        startedAt = startedAt,
        itemStartedAt = itemStartedAt,
        currentIndex = currentItemIndex,
        pausedAt = pausedAt,
        pausedTotalMs = pausedTotalMs,
        restEndsAt = restEndsAt,
        setTimerSetId = setTimerSetId,
        setTimerEndsAt = setTimerEndsAt
    )
}
