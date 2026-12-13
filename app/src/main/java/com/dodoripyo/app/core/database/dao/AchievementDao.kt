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

    @Query("SELECT * FROM achievement")
    suspend fun getAll(): List<AchievementEntity>

    /** 끝난 세션에서 목표 BPM 이상으로 완료한 세트가 있는 곡. */
    @Query(
        "SELECT DISTINCT song.id FROM set_log " +
            "JOIN session_item ON session_item.id = set_log.session_item_id " +
            "JOIN practice_session ON practice_session.id = session_item.session_id " +
            "JOIN practice_item ON practice_item.id = session_item.item_id " +
            "JOIN song ON song.id = practice_item.song_id " +
            "WHERE practice_session.status = 'DONE' AND set_log.done_at IS NOT NULL " +
            "AND song.target_bpm IS NOT NULL AND set_log.bpm >= song.target_bpm"
    )
    suspend fun getReachedSongIds(): List<String>
}
