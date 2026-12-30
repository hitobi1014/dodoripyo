package com.dodoripyo.app.data.repository

import android.content.Context
import com.dodoripyo.app.R
import com.dodoripyo.app.core.database.dao.ItemCategoryDao
import com.dodoripyo.app.core.database.entity.CategoryKind
import com.dodoripyo.app.core.database.entity.ItemCategoryEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * 첫 실행 때 기본 카테고리(곡, 기본기)를 만든다(Q29). 기본 악기는 만들지 않는다.
 * 완료 플래그로 한 번만 실행하고, 플래그를 남기기 전에 앱이 꺼져도
 * id가 고정이라 다시 실행할 때 중복이 생기지 않는다.
 */
class DefaultDataInitializer @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val categoryDao: ItemCategoryDao,
    private val settingsRepository: SettingsRepository
) {
    suspend fun initialize() {
        if (settingsRepository.isDefaultDataInitialized()) return
        categoryDao.insertIfAbsent(listOf(songCategory(), basicsCategory()))
        settingsRepository.markDefaultDataInitialized()
    }

    /** 곡 카테고리 id. 아직 없으면(초기화 전, 삭제됨) 만든다. */
    suspend fun ensureSongCategory(): String {
        val existing = categoryDao.observeAll().first().firstOrNull { it.kind == CategoryKind.SONG }
        if (existing != null) return existing.id
        categoryDao.insertIfAbsent(listOf(songCategory()))
        return SONG_CATEGORY_ID
    }

    /** 교재 카테고리 id. 첫 교재를 만들 때 목록 맨 뒤에 생긴다. */
    suspend fun ensureBookCategory(): String {
        val all = categoryDao.observeAll().first()
        all.firstOrNull { it.kind == CategoryKind.BOOK }?.let { return it.id }
        val category = ItemCategoryEntity(
            id = BOOK_CATEGORY_ID,
            name = context.getString(R.string.default_category_book),
            sortOrder = (all.maxOfOrNull { it.sortOrder } ?: -1) + 1,
            kind = CategoryKind.BOOK,
            updatedAt = System.currentTimeMillis()
        )
        categoryDao.insertIfAbsent(listOf(category))
        return BOOK_CATEGORY_ID
    }

    private fun songCategory() = ItemCategoryEntity(
        id = SONG_CATEGORY_ID,
        name = context.getString(R.string.default_category_song),
        sortOrder = 0,
        kind = CategoryKind.SONG,
        updatedAt = System.currentTimeMillis()
    )

    private fun basicsCategory() = ItemCategoryEntity(
        id = BASICS_CATEGORY_ID,
        name = context.getString(R.string.default_category_basics),
        sortOrder = 1,
        kind = CategoryKind.CUSTOM,
        updatedAt = System.currentTimeMillis()
    )

    companion object {
        const val SONG_CATEGORY_ID = "7a1f3c52-9d4e-4b8a-a6f0-2c5e8b1d4a01"
        const val BASICS_CATEGORY_ID = "7a1f3c52-9d4e-4b8a-a6f0-2c5e8b1d4a02"
        const val BOOK_CATEGORY_ID = "7a1f3c52-9d4e-4b8a-a6f0-2c5e8b1d4a03"
    }
}
