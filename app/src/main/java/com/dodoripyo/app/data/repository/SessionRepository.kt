package com.dodoripyo.app.data.repository

import androidx.room.withTransaction
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.ActiveSessionStateEntity
import com.dodoripyo.app.core.database.entity.PracticeItemEntity
import com.dodoripyo.app.core.database.entity.PracticeSessionEntity
import com.dodoripyo.app.core.database.entity.SessionItemEntity
import com.dodoripyo.app.core.database.entity.SessionSource
import com.dodoripyo.app.core.database.entity.SessionStatus
import com.dodoripyo.app.core.database.entity.SetLogEntity
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionSet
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

/**
 * 진행 중 세션. 한 번에 하나만 있으며 모든 변경을 바로 DB에 쓴다.
 * [now]는 테스트에서 시각을 정하려고 받는다.
 */
class SessionRepository @Inject constructor(private val database: AppDatabase) {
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
        database.practiceItemDao().observeAll()
    ) { session, state, rows, sets, items ->
        if (session == null || session.status != SessionStatus.IN_PROGRESS || state?.sessionId != id) {
            return@combine null
        }
        val itemsById = items.associateBy { it.id }
        val setsByRow = sets.groupBy { it.sessionItemId }
        ActiveSession(
            id = id,
            instrumentId = session.instrumentId,
            routineId = session.routineId,
            clock = state.toClock(session.startedAt),
            entries = rows.mapNotNull { row ->
                val item = itemsById[row.itemId] ?: return@mapNotNull null
                SessionEntry(
                    id = row.id,
                    itemId = item.id,
                    name = item.name,
                    type = ItemType.valueOf(item.type.name),
                    restSeconds = row.restSeconds,
                    activeSeconds = row.activeSeconds,
                    sets = setsByRow[row.id].orEmpty().map {
                        SessionSet(it.id, it.target, it.actual, it.doneAt != null)
                    }
                )
            }
        )
    }

    /**
     * 세션을 시작하고 id를 돌려준다. 이미 진행 중이면 새로 만들지 않고 그 id를 돌려준다.
     * [routineId]가 있으면 루틴의 항목과 목표를 복사하고, 없으면 빈 세션이다.
     */
    suspend fun start(instrumentId: String, routineId: String? = null, now: Long = System.currentTimeMillis()): String =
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

    private suspend fun insertEntry(
        sessionId: String,
        index: Int,
        item: PracticeItemEntity,
        targets: List<Int>,
        restSeconds: Int,
        now: Long
    ) {
        val rowId = UUID.randomUUID().toString()
        database.sessionItemDao().insert(
            SessionItemEntity(rowId, sessionId, item.id, index, 0, null, null, null, null, restSeconds, now)
        )
        targets.forEachIndexed { setIndex, target ->
            database.setLogDao().insert(
                SetLogEntity(UUID.randomUUID().toString(), rowId, setIndex, target, target, null, null, now)
            )
        }
    }

    /** 항목을 맨 뒤에 더한다. 목표와 휴식은 항목의 기본값이다. */
    suspend fun addItem(itemId: String, now: Long = System.currentTimeMillis()) = change(now) { sessionId, clock ->
        val item = database.practiceItemDao().observeById(itemId).first() ?: return@change clock
        val count = database.sessionItemDao().getBySession(sessionId).size
        insertEntry(sessionId, count, item, item.defaultTargets, item.restSeconds, now)
        if (count == 0) clock.restartItem(now) else clock
    }

    /** [index] 번째 항목을 현재 항목으로 만든다. */
    suspend fun moveTo(index: Int, now: Long = System.currentTimeMillis()) = change(now) { sessionId, clock ->
        move(sessionId, clock, index, now)
    }

    /** 세트를 체크하거나 되돌린다. 체크하면 그 항목에 남은 세트가 있을 때 휴식을 시작한다. */
    suspend fun setDone(setId: String, isDone: Boolean, now: Long = System.currentTimeMillis()) =
        change(now) { sessionId, clock ->
            val sets = database.setLogDao().getBySession(sessionId)
            val set = sets.firstOrNull { it.id == setId } ?: return@change clock
            val rows = database.sessionItemDao().getBySession(sessionId)
            val index = rows.indexOfFirst { it.id == set.sessionItemId }
            database.setLogDao().update(set.copy(doneAt = now.takeIf { isDone }, updatedAt = now))
            val moved = move(sessionId, clock, index, now)
            val hasMore = sets.any { it.sessionItemId == set.sessionItemId && it.id != setId && it.doneAt == null }
            if (isDone && hasMore) moved.startRest(now, rows[index].restSeconds) else moved.endRest()
        }

    suspend fun pause(now: Long = System.currentTimeMillis()) = change(now) { _, clock -> clock.pause(now) }

    suspend fun resume(now: Long = System.currentTimeMillis()) = change(now) { _, clock -> clock.resume(now) }

    suspend fun endRest(now: Long = System.currentTimeMillis()) = change(now) { _, clock -> clock.endRest() }

    /** 미완료 세트를 지우고(Q20) 세션을 완료한다. */
    suspend fun finish(now: Long = System.currentTimeMillis()) = database.withTransaction {
        val session = database.practiceSessionDao().findInProgress() ?: return@withTransaction
        val clock = database.activeSessionStateDao().get()?.toClock(session.startedAt) ?: return@withTransaction
        addSeconds(session.id, clock.currentIndex, (clock.itemElapsedMs(now) / 1000).toInt(), now)
        val sets = database.setLogDao().getBySession(session.id)
        database.setLogDao().deleteUncompletedBySession(session.id)
        database.practiceSessionDao().update(
            session.copy(
                endedAt = now,
                activeSeconds = (clock.elapsedMs(now) / 1000).toInt(),
                status = SessionStatus.DONE,
                routineCompleted = session.routineId != null && sets.isNotEmpty() && sets.all { it.doneAt != null },
                updatedAt = now
            )
        )
        database.activeSessionStateDao().clear()
    }

    private suspend fun move(sessionId: String, clock: SessionClock, index: Int, now: Long): SessionClock {
        if (index !in database.sessionItemDao().getBySession(sessionId).indices) return clock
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
    private suspend fun change(now: Long, block: suspend (sessionId: String, clock: SessionClock) -> SessionClock) =
        database.withTransaction {
            val session = database.practiceSessionDao().findInProgress() ?: return@withTransaction
            val current = database.activeSessionStateDao().get()?.toClock(session.startedAt)
                ?: return@withTransaction
            database.activeSessionStateDao().upsert(state(session.id, block(session.id, current), now))
        }

    private fun state(sessionId: String, clock: SessionClock, now: Long) = ActiveSessionStateEntity(
        id = ActiveSessionStateEntity.SINGLE_ROW_ID,
        sessionId = sessionId,
        currentItemIndex = clock.currentIndex,
        restEndsAt = clock.restEndsAt,
        pausedAt = clock.pausedAt,
        pausedTotalMs = clock.pausedTotalMs,
        itemStartedAt = clock.itemStartedAt,
        updatedAt = now
    )

    private fun ActiveSessionStateEntity.toClock(startedAt: Long) =
        SessionClock(startedAt, itemStartedAt, currentItemIndex, pausedAt, pausedTotalMs, restEndsAt)
}
