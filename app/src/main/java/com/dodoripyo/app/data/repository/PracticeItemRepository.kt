package com.dodoripyo.app.data.repository

import androidx.compose.foundation.lazy.items
import androidx.room.withTransaction
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.PracticeItemEntity
import com.dodoripyo.app.core.database.entity.PracticeItemType
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** 모든 악기가 함께 쓰는 연습 항목 라이브러리(Q18). */
class PracticeItemRepository @Inject constructor(
    private val database: AppDatabase,
    private val categoryRepository: CategoryRepository
) {
    /** 카테고리 순서대로 묶은 보관하지 않은 항목. 항목은 이름순이고 빈 카테고리도 들어 있다. */
    fun observeGroups(): Flow<List<ItemGroup>> = combine(
        categoryRepository.observeCategories(),
        database.practiceItemDao().observeActive()
    ) { categories, items ->
        val byCategory = items.groupBy { it.categoryId }
        categories.map { category -> ItemGroup(category, byCategory[category.id].orEmpty().map { it.toItem() }) }
    }

    /** 항목 선택용. 카테고리 안에서 [instrumentId] 악기로 최근에 쓴 항목이 위로 온다. */
    fun observePickerGroups(instrumentId: String?): Flow<List<ItemGroup>> {
        val lastUsed = if (instrumentId == null) {
            flowOf(emptyList())
        } else {
            database.sessionItemDao().observeLastUsed(instrumentId)
        }
        return combine(observeGroups(), lastUsed) { groups, used ->
            val usedAt = used.associate { it.itemId to it.lastUsedAt }
            // 정렬이 안정적이라 쓴 적 없는 항목은 이름순이 유지된다.
            groups.map { group -> group.copy(items = group.items.sortedByDescending { usedAt[it.id] ?: 0L }) }
        }
    }

    fun observeItem(id: String): Flow<PracticeItem?> = database.practiceItemDao().observeById(id).map { it?.toItem() }

    /** 루틴에 담겼거나 연습 기록이 있으면 타입을 바꿀 때 저장된 목표가 다른 뜻이 되므로 바꾸지 않는다. */
    suspend fun isTypeLocked(id: String): Boolean =
        database.routineItemDao().countActiveUses(id) > 0 || database.sessionItemDao().countByItem(id) > 0

    /**
     * [item]의 id가 비어 있으면 만들고 아니면 고친다. 저장한 항목의 id를 돌려준다.
     * 곡이나 교재에서 생긴 항목은 그쪽에서만 바꾸므로 건드리지 않는다(Q27).
     */
    suspend fun save(item: PracticeItem): String = database.withTransaction {
        val dao = database.practiceItemDao()
        val now = System.currentTimeMillis()
        val current = if (item.id.isEmpty()) null else dao.observeById(item.id).first()
        if (current != null && current.isLinked) return@withTransaction current.id
        val id = current?.id ?: UUID.randomUUID().toString()
        val entity = PracticeItemEntity(
            id = id,
            categoryId = item.categoryId,
            name = item.name.trim(),
            type = current?.type?.takeIf { isTypeLocked(id) } ?: PracticeItemType.valueOf(item.type.name),
            defaultTargets = item.targets,
            restSeconds = item.restSeconds,
            memo = item.memo?.trim()?.ifEmpty { null },
            songId = null,
            xpPerRep = item.xpPerRep,
            lastBpm = current?.lastBpm,
            lastBeats = current?.lastBeats,
            lastSubdivision = current?.lastSubdivision,
            lastSound = current?.lastSound,
            lastBeatUnit = current?.lastBeatUnit,
            lastRhythm = current?.lastRhythm,
            lastAccents = current?.lastAccents,
            archivedAt = current?.archivedAt,
            updatedAt = now
        )
        if (current == null) dao.insert(entity) else dao.update(entity)
        id
    }

    /** 지난 기록이 참조하므로 지우지 않고 보관한다. */
    suspend fun archive(id: String) {
        val dao = database.practiceItemDao()
        val item = dao.observeById(id).first() ?: return
        if (!item.isLinked) dao.archive(id, System.currentTimeMillis())
    }

    private fun PracticeItemEntity.toItem() = PracticeItem(
        id = id,
        categoryId = categoryId,
        name = name,
        type = ItemType.valueOf(type.name),
        targets = defaultTargets,
        songId = songId,
        restSeconds = restSeconds,
        memo = memo,
        xpPerRep = xpPerRep,
        bookId = bookId,
        sectionId = sectionId
    )

    private val PracticeItemEntity.isLinked: Boolean get() = songId != null || bookId != null
}
