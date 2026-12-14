package com.dodoripyo.app.data.repository

import androidx.room.withTransaction
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.AchievementEntity
import com.dodoripyo.app.domain.progress.Achievement
import com.dodoripyo.app.domain.progress.AchievementChecker
import com.dodoripyo.app.domain.progress.AchievementStats
import com.dodoripyo.app.domain.progress.AchievementType
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 업적은 기록과 따로 저장해, 기록이 지워져도 남는다. */
class AchievementRepository @Inject constructor(private val database: AppDatabase) {
    fun observeEarned(): Flow<List<Achievement>> =
        database.achievementDao().observeAll().map { list -> list.mapNotNull { it.toAchievement() } }

    /** [stats]로 새로 얻은 업적을 저장하고 돌려준다. 곡 업적은 여기에서 곡을 찾는다. */
    suspend fun award(stats: AchievementStats, now: Long): List<Achievement> = database.withTransaction {
        val dao = database.achievementDao()
        val earned = dao.getAll().mapNotNull { it.toAchievement() }.toSet()
        val withSongs = stats.copy(reachedSongIds = dao.getReachedSongIds().toSet())
        AchievementChecker.newAchievements(withSongs, earned).onEach {
            dao.insert(AchievementEntity(UUID.randomUUID().toString(), it.type.name, it.refId, now, now))
        }
    }

    // 앱이 모르는 종류는 건너뛴다.
    private fun AchievementEntity.toAchievement(): Achievement? =
        AchievementType.entries.firstOrNull { it.name == type }?.let { Achievement(it, refId) }
}
