package com.dodoripyo.app.data.repository

import androidx.room.withTransaction
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.RoutineEntity
import com.dodoripyo.app.core.database.entity.RoutineItemEntity
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.Routine
import com.dodoripyo.app.domain.model.RoutineEntry
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

private const val RECENT_COUNT = 5

class RoutineRepository @Inject constructor(private val database: AppDatabase) {
    /** 보관하지 않은 루틴. 만든 순서이며 즐겨찾기가 앞에 온다. */
    fun observeRoutines(): Flow<List<Routine>> = combine(
        database.routineDao().observeActive(),
        database.routineItemDao().observeAll(),
        database.practiceItemDao().observeAll(),
        database.sessionItemDao().observeDurations()
    ) { routines, routineItems, items, durations ->
        val itemsById = items.associateBy { it.id }
        val averages = durations.groupBy({ it.itemId }, { it.seconds })
            .mapValues { (_, seconds) -> seconds.take(RECENT_COUNT).average().toInt() }
        val entries = routineItems.groupBy { it.routineId }
        routines.map { routine ->
            Routine(
                id = routine.id,
                name = routine.name,
                folder = routine.folder,
                favorite = routine.favorite,
                instrumentId = routine.instrumentId,
                entries = entries[routine.id].orEmpty().mapNotNull { row ->
                    val item = itemsById[row.itemId] ?: return@mapNotNull null
                    RoutineEntry(
                        id = row.id,
                        itemId = item.id,
                        name = item.name,
                        type = ItemType.valueOf(item.type.name),
                        targets = row.targets,
                        restSeconds = row.restSeconds,
                        isArchivedItem = item.archivedAt != null,
                        averageSeconds = averages[item.id]
                    )
                }
            )
        }
    }

    /** [routine]의 id가 비어 있으면 만들고 아니면 고친다. 칸의 순서는 목록 순서다. */
    suspend fun save(routine: Routine): String = database.withTransaction {
        val dao = database.routineDao()
        val itemDao = database.routineItemDao()
        val now = System.currentTimeMillis()
        val current = if (routine.id.isEmpty()) null else dao.observeById(routine.id).first()
        val id = current?.id ?: UUID.randomUUID().toString()
        val entity = RoutineEntity(
            id = id,
            name = routine.name.trim(),
            folder = routine.folder?.trim()?.ifEmpty { null },
            favorite = routine.favorite,
            instrumentId = routine.instrumentId,
            sortOrder = current?.sortOrder ?: (dao.maxSortOrder() + 1),
            archivedAt = current?.archivedAt,
            updatedAt = now
        )
        if (current == null) dao.insert(entity) else dao.update(entity)

        val oldIds = itemDao.observeByRoutine(id).first().map { it.id }.toSet()
        (oldIds - routine.entries.map { it.id }.toSet()).forEach { itemDao.deleteById(it) }
        routine.entries.forEachIndexed { index, entry ->
            val row = RoutineItemEntity(entry.id, id, entry.itemId, index, entry.targets, entry.restSeconds, now)
            if (entry.id in oldIds) itemDao.update(row) else itemDao.insert(row)
        }
        id
    }

    suspend fun setFavorite(id: String, favorite: Boolean) =
        database.routineDao().setFavorite(id, favorite, System.currentTimeMillis())

    suspend fun archive(id: String) = database.routineDao().archive(id, System.currentTimeMillis())

    /** 폴더, 악기, 항목과 목표를 그대로 옮긴 [name] 루틴을 만든다. 즐겨찾기는 옮기지 않는다. */
    suspend fun duplicate(id: String, name: String): String? {
        val source = observeRoutines().first().firstOrNull { it.id == id } ?: return null
        return save(
            source.copy(
                id = "",
                name = name,
                favorite = false,
                entries = source.entries.map { it.copy(id = UUID.randomUUID().toString()) }
            )
        )
    }
}
