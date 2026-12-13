package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.RoutineItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineItemDao {
    @Insert
    suspend fun insert(routineItem: RoutineItemEntity)

    @Update
    suspend fun update(routineItem: RoutineItemEntity)

    @Query("SELECT * FROM routine_item WHERE routine_id = :routineId ORDER BY sort_order")
    fun observeByRoutine(routineId: String): Flow<List<RoutineItemEntity>>

    @Query("DELETE FROM routine_item WHERE id = :id")
    suspend fun deleteById(id: String)
}
