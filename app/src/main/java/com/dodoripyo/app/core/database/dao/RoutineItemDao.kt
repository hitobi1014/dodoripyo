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

    @Query("SELECT * FROM routine_item ORDER BY sort_order")
    fun observeAll(): Flow<List<RoutineItemEntity>>

    /** 보관하지 않은 루틴 중 [itemId] 항목을 담은 칸의 수. */
    @Query(
        "SELECT COUNT(*) FROM routine_item JOIN routine ON routine.id = routine_item.routine_id " +
            "WHERE routine_item.item_id = :itemId AND routine.archived_at IS NULL"
    )
    suspend fun countActiveUses(itemId: String): Int
}
