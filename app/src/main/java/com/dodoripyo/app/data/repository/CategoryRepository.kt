package com.dodoripyo.app.data.repository

import androidx.room.withTransaction
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.CategoryKind
import com.dodoripyo.app.core.database.entity.ItemCategoryEntity
import com.dodoripyo.app.domain.model.ItemCategory
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** 연습 항목 카테고리 저장소. '곡'과 '교재' 카테고리는 이름 변경과 보관을 할 수 없다. */
class CategoryRepository @Inject constructor(private val database: AppDatabase) {
    private val categoryDao = database.itemCategoryDao()
    private val itemDao = database.practiceItemDao()

    /** 보관하지 않은 카테고리를 sort_order 순으로. */
    fun observeCategories(): Flow<List<ItemCategory>> = withItemCounts(categoryDao.observeActive())

    fun observeArchivedCategories(): Flow<List<ItemCategory>> = withItemCounts(categoryDao.observeArchived())

    suspend fun add(name: String): String = database.withTransaction {
        val id = UUID.randomUUID().toString()
        categoryDao.insert(
            ItemCategoryEntity(id, name.trim(), nextSortOrder(), CategoryKind.CUSTOM, System.currentTimeMillis())
        )
        id
    }

    suspend fun rename(id: String, name: String) {
        val category = editable(id) ?: return
        categoryDao.update(category.copy(name = name.trim(), updatedAt = System.currentTimeMillis()))
    }

    /** [ids] 순서대로 sort_order를 다시 매긴다. */
    suspend fun reorder(ids: List<String>) = database.withTransaction {
        val now = System.currentTimeMillis()
        val categories = categoryDao.observeActive().first().associateBy { it.id }
        ids.mapNotNull { categories[it] }.forEachIndexed { index, category ->
            if (category.sortOrder != index) categoryDao.update(category.copy(sortOrder = index, updatedAt = now))
        }
    }

    /** 카테고리와 그 안의 항목을 함께 보관한다. */
    suspend fun archive(id: String) = database.withTransaction {
        val category = editable(id) ?: return@withTransaction
        val now = System.currentTimeMillis()
        categoryDao.update(category.copy(archivedAt = now, updatedAt = now))
        itemDao.archiveByCategory(id, now)
    }

    /** 목록 맨 뒤로 되살리고, 함께 보관했던 항목도 되살린다. */
    suspend fun unarchive(id: String) = database.withTransaction {
        val category = categoryDao.observeById(id).first() ?: return@withTransaction
        val archivedAt = category.archivedAt ?: return@withTransaction
        val now = System.currentTimeMillis()
        categoryDao.update(category.copy(archivedAt = null, sortOrder = nextSortOrder(), updatedAt = now))
        itemDao.unarchiveByCategory(id, archivedAt, now)
    }

    private suspend fun editable(id: String): ItemCategoryEntity? =
        categoryDao.observeById(id).first()?.takeIf { it.kind == CategoryKind.CUSTOM }

    private suspend fun nextSortOrder(): Int =
        (categoryDao.observeActive().first().maxOfOrNull { it.sortOrder } ?: -1) + 1

    // 항목 수는 보관하지 않은 항목만 센다.
    private fun withItemCounts(categories: Flow<List<ItemCategoryEntity>>): Flow<List<ItemCategory>> =
        combine(categories, itemDao.observeActive()) { list, items ->
            val counts = items.groupingBy { it.categoryId }.eachCount()
            list.map {
                ItemCategory(
                    id = it.id,
                    name = it.name,
                    isSong = it.kind == CategoryKind.SONG,
                    itemCount = counts[it.id] ?: 0,
                    isBook = it.kind == CategoryKind.BOOK
                )
            }
        }
}
