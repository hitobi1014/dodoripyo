package com.dodoripyo.app.core.database

import androidx.room.withTransaction
import com.dodoripyo.app.core.backup.BackupAchievement
import com.dodoripyo.app.core.backup.BackupActiveSession
import com.dodoripyo.app.core.backup.BackupInstrument
import com.dodoripyo.app.core.backup.BackupItemCategory
import com.dodoripyo.app.core.backup.BackupPracticeItem
import com.dodoripyo.app.core.backup.BackupRoutine
import com.dodoripyo.app.core.backup.BackupRoutineItem
import com.dodoripyo.app.core.backup.BackupSession
import com.dodoripyo.app.core.backup.BackupSessionItem
import com.dodoripyo.app.core.backup.BackupSetLog
import com.dodoripyo.app.core.backup.BackupSong
import com.dodoripyo.app.core.backup.BackupTables
import com.dodoripyo.app.core.database.entity.AchievementEntity
import com.dodoripyo.app.core.database.entity.ActiveSessionStateEntity
import com.dodoripyo.app.core.database.entity.InstrumentEntity
import com.dodoripyo.app.core.database.entity.ItemCategoryEntity
import com.dodoripyo.app.core.database.entity.PracticeItemEntity
import com.dodoripyo.app.core.database.entity.PracticeSessionEntity
import com.dodoripyo.app.core.database.entity.RoutineEntity
import com.dodoripyo.app.core.database.entity.RoutineItemEntity
import com.dodoripyo.app.core.database.entity.SessionItemEntity
import com.dodoripyo.app.core.database.entity.SetLogEntity
import com.dodoripyo.app.core.database.entity.SongEntity

/** 모든 테이블을 한 트랜잭션에서 읽어 서로 어긋나지 않게 한다. */
suspend fun AppDatabase.readBackupTables(): BackupTables = withTransaction {
    val dao = backupDao()
    BackupTables(
        instruments = dao.getInstruments().map { it.toBackup() },
        songs = dao.getSongs().map { it.toBackup() },
        itemCategories = dao.getItemCategories().map { it.toBackup() },
        practiceItems = dao.getPracticeItems().map { it.toBackup() },
        routines = dao.getRoutines().map { it.toBackup() },
        routineItems = dao.getRoutineItems().map { it.toBackup() },
        practiceSessions = dao.getPracticeSessions().map { it.toBackup() },
        sessionItems = dao.getSessionItems().map { it.toBackup() },
        setLogs = dao.getSetLogs().map { it.toBackup() },
        achievements = dao.getAchievements().map { it.toBackup() },
        activeSessionStates = dao.getActiveSessionStates().map { it.toBackup() }
    )
}

internal fun InstrumentEntity.toBackup() = BackupInstrument(
    id = id,
    name = name,
    color = color,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

internal fun SongEntity.toBackup() = BackupSong(
    id = id,
    title = title,
    composer = composer,
    memo = memo,
    bpm = bpm,
    targetBpm = targetBpm,
    beatsPerBar = beatsPerBar,
    beatUnit = beatUnit,
    bpmBasis = bpmBasis.name,
    subdivision = subdivision,
    accentFirst = accentFirst,
    sound = sound.name,
    instrumentId = instrumentId,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

internal fun ItemCategoryEntity.toBackup() = BackupItemCategory(
    id = id,
    name = name,
    sortOrder = sortOrder,
    kind = kind.name,
    updatedAt = updatedAt,
    archivedAt = archivedAt
)

internal fun PracticeItemEntity.toBackup() = BackupPracticeItem(
    id = id,
    categoryId = categoryId,
    name = name,
    type = type.name,
    defaultTargets = defaultTargets,
    restSeconds = restSeconds,
    memo = memo,
    songId = songId,
    xpPerRep = xpPerRep,
    lastBpm = lastBpm,
    lastBeats = lastBeats,
    lastSubdivision = lastSubdivision,
    lastSound = lastSound?.name,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

internal fun RoutineEntity.toBackup() = BackupRoutine(
    id = id,
    name = name,
    folder = folder,
    favorite = favorite,
    instrumentId = instrumentId,
    sortOrder = sortOrder,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

internal fun RoutineItemEntity.toBackup() = BackupRoutineItem(
    id = id,
    routineId = routineId,
    itemId = itemId,
    sortOrder = sortOrder,
    targets = targets,
    restSeconds = restSeconds,
    updatedAt = updatedAt
)

internal fun PracticeSessionEntity.toBackup() = BackupSession(
    id = id,
    instrumentId = instrumentId,
    routineId = routineId,
    startedAt = startedAt,
    endedAt = endedAt,
    activeSeconds = activeSeconds,
    status = status.name,
    source = source.name,
    routineCompleted = routineCompleted,
    memo = memo,
    updatedAt = updatedAt
)

internal fun SessionItemEntity.toBackup() = BackupSessionItem(
    id = id,
    sessionId = sessionId,
    itemId = itemId,
    sortOrder = sortOrder,
    activeSeconds = activeSeconds,
    metroBpm = metroBpm,
    metroBeats = metroBeats,
    metroSubdivision = metroSubdivision,
    memo = memo,
    restSeconds = restSeconds,
    updatedAt = updatedAt
)

internal fun SetLogEntity.toBackup() = BackupSetLog(
    id = id,
    sessionItemId = sessionItemId,
    setIndex = setIndex,
    target = target,
    actual = actual,
    bpm = bpm,
    doneAt = doneAt,
    updatedAt = updatedAt
)

internal fun AchievementEntity.toBackup() = BackupAchievement(
    id = id,
    type = type,
    refId = refId,
    achievedAt = achievedAt,
    updatedAt = updatedAt
)

internal fun ActiveSessionStateEntity.toBackup() = BackupActiveSession(
    id = id,
    sessionId = sessionId,
    currentItemIndex = currentItemIndex,
    restEndsAt = restEndsAt,
    pausedAt = pausedAt,
    pausedTotalMs = pausedTotalMs,
    itemStartedAt = itemStartedAt,
    setTimerSetId = setTimerSetId,
    setTimerEndsAt = setTimerEndsAt,
    updatedAt = updatedAt
)
