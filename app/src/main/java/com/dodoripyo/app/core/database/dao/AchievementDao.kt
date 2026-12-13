package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.dodoripyo.app.core.database.entity.AchievementEntity
import kotlinx.coroutines.flow.Flow

/** 업적은 한 번 받으면 유지하므로 수정·삭제가 없다. */
@Dao
interface AchievementDao {
    @Insert
    suspend fun insert(achievement: AchievementEntity)

    @Query("SELECT * FROM achievement ORDER BY achieved_at DESC")
    fun observeAll(): Flow<List<AchievementEntity>>
}
