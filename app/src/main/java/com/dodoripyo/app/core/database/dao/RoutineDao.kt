package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.RoutineEntity
import kotlinx.coroutines.flow.Flow

/** 사용자 데이터는 삭제하지 않고 archived_at으로 보관한다. */
@Dao
interface RoutineDao {
    @Insert
    suspend fun insert(routine: RoutineEntity)

    @Update
    suspend fun update(routine: RoutineEntity)

    @Query("SELECT * FROM routine WHERE archived_at IS NULL ORDER BY favorite DESC, sort_order")
    fun observeActive(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routine WHERE id = :id")
    fun observeById(id: String): Flow<RoutineEntity?>

    /** 보관한 루틴의 이름도 지난 기록에 보여 준다. */
    @Query("SELECT name FROM routine WHERE id = :id")
    fun observeName(id: String): Flow<String?>

    @Query("UPDATE routine SET archived_at = :archivedAt, updated_at = :archivedAt WHERE id = :id")
    suspend fun archive(id: String, archivedAt: Long)

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM routine")
    suspend fun maxSortOrder(): Int

    @Query("UPDATE routine SET favorite = :favorite, updated_at = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean, updatedAt: Long)
}
