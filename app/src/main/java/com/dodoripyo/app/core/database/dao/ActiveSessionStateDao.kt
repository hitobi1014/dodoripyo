package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.dodoripyo.app.core.database.entity.ActiveSessionStateEntity
import kotlinx.coroutines.flow.Flow

/** 한 행짜리 테이블. 저장은 upsert 하나로 한다. */
@Dao
interface ActiveSessionStateDao {
    @Upsert
    suspend fun upsert(state: ActiveSessionStateEntity)

    @Query("SELECT * FROM active_session_state LIMIT 1")
    fun observe(): Flow<ActiveSessionStateEntity?>

    @Query("DELETE FROM active_session_state")
    suspend fun clear()

    @Query("SELECT * FROM active_session_state LIMIT 1")
    suspend fun get(): ActiveSessionStateEntity?
}
