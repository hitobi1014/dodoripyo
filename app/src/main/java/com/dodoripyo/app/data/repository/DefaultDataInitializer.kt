package com.dodoripyo.app.data.repository

import android.content.Context
import com.dodoripyo.app.R
import com.dodoripyo.app.core.database.dao.ItemCategoryDao
import com.dodoripyo.app.core.database.entity.CategoryKind
import com.dodoripyo.app.core.database.entity.ItemCategoryEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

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
        val now = System.currentTimeMillis()
        categoryDao.insertIfAbsent(
            listOf(
                ItemCategoryEntity(
                    id = SONG_CATEGORY_ID,
                    name = context.getString(R.string.default_category_song),
                    sortOrder = 0,
                    kind = CategoryKind.SONG,
                    updatedAt = now
                ),
                ItemCategoryEntity(
                    id = BASICS_CATEGORY_ID,
                    name = context.getString(R.string.default_category_basics),
                    sortOrder = 1,
                    kind = CategoryKind.CUSTOM,
                    updatedAt = now
                )
            )
        )
        settingsRepository.markDefaultDataInitialized()
    }

    companion object {
        const val SONG_CATEGORY_ID = "7a1f3c52-9d4e-4b8a-a6f0-2c5e8b1d4a01"
        const val BASICS_CATEGORY_ID = "7a1f3c52-9d4e-4b8a-a6f0-2c5e8b1d4a02"
    }
}
