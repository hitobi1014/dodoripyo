package com.dodoripyo.app.data.repository

import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.PracticeItemEntity
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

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

    private fun PracticeItemEntity.toItem() = PracticeItem(
        id = id,
        categoryId = categoryId,
        name = name,
        type = ItemType.valueOf(type.name),
        targets = defaultTargets,
        songId = songId
    )
}
