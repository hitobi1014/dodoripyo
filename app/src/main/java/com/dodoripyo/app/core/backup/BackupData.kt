package com.dodoripyo.app.core.backup

import kotlinx.serialization.Serializable

/**
 * 백업 파일 하나의 내용. Room 엔티티와 따로 두어 스키마가 바뀌어도 파일 형식을 지킨다.
 * enum은 이름 문자열로, 시각은 epoch 밀리초로 담는다.
 * 형식을 바꾸면 [FORMAT_VERSION]을 올린다.
 */
@Serializable
data class BackupData(
    val formatVersion: Int,
    val appVersion: String,
    val exportedAt: Long,
    val dbSchemaVersion: Int,
    val tables: BackupTables,
    val settings: BackupSettings
) {
    companion object {
        const val FORMAT_VERSION = 15
    }
}

/** Room의 테이블 17개. 보관한 행도 모두 담는다. */
@Serializable
data class BackupTables(
    val instruments: List<BackupInstrument>,
    val songs: List<BackupSong>,
    val itemCategories: List<BackupItemCategory>,
    val practiceItems: List<BackupPracticeItem>,
    val routines: List<BackupRoutine>,
    val routineItems: List<BackupRoutineItem>,
    val practiceSessions: List<BackupSession>,
    val sessionItems: List<BackupSessionItem>,
    val setLogs: List<BackupSetLog>,
    val achievements: List<BackupAchievement>,
    val activeSessionStates: List<BackupActiveSession>,
    val books: List<BackupBook> = emptyList(),
    val bookChapters: List<BackupBookChapter> = emptyList(),
    val songFolders: List<BackupSongFolder> = emptyList(),
    val songFolderItems: List<BackupSongFolderItem> = emptyList(),
    val bookSections: List<BackupBookSection> = emptyList(),
    val itemNotes: List<BackupItemNote> = emptyList()
)

/** 사용자 설정과 메트로놈의 마지막 값. 권한을 물었는지 같은 기기 상태는 담지 않는다. */
@Serializable
data class BackupSettings(
    val defaultInstrumentId: String?,
    val a4Hz: Int,
    val noteNaming: String,
    val defaultSound: String,
    val volume: Float,
    val accentColor: String,
    val streakMinMinutes: Int,
    val lastTab: String,
    val metronomeBpm: Int,
    val metronomeBeatsPerBar: Int,
    val metronomeSubdivision: Int,
    val metronomeAccentFirst: Boolean,
    val metronomeBeatUnit: Int,
    val metronomeBpmBasis: String,
    val metronomeSongId: String?,
    val metronomeRhythm: String? = null,
    val metronomeAccents: String? = null,
    val countInBars: Int = 0,
    val tempoTrainerOn: Boolean = false,
    val tempoTrainerStartBpm: Int = 80,
    val tempoTrainerTargetBpm: Int = 120,
    val tempoTrainerStep: Int = 4,
    val tempoTrainerEveryBars: Int = 4,
    val miniMetronomeExpanded: Boolean = true,
    val sectionLoop: Boolean = true,
    val polyrhythm: BackupPolyrhythm = BackupPolyrhythm(),
    val homeIcon: String? = null,
    val reminder: BackupReminder = BackupReminder(),
    val tunerKey: String? = null,
    val sessionTunerOn: Boolean = false
)

/** 연습 알림. 시각은 자정부터의 분, 요일은 월요일 1 ~ 일요일 7이다. */
@Serializable
data class BackupReminder(
    val on: Boolean = false,
    val minuteOfDay: Int? = null,
    val days: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7)
)

/** 폴리리듬의 마지막 설정. */
@Serializable
data class BackupPolyrhythm(
    val selected: Boolean = false,
    val bpm: Int = 60,
    val upper: BackupPolyrhythmLine = BackupPolyrhythmLine(count = 3, sound = "CLICK"),
    val lower: BackupPolyrhythmLine = BackupPolyrhythmLine(count = 2, sound = "WOOD")
)

@Serializable
data class BackupPolyrhythmLine(
    val count: Int = 1,
    val sound: String = "CLICK",
    val volume: Float = 1f,
    val on: Boolean = true
)

@Serializable
data class BackupInstrument(
    val id: String,
    val name: String,
    val color: Int,
    val archivedAt: Long?,
    val updatedAt: Long,
    val key: String? = null
)

@Serializable
data class BackupSong(
    val id: String,
    val title: String,
    val composer: String?,
    val memo: String?,
    val bpm: Int,
    val targetBpm: Int?,
    val beatsPerBar: Int,
    val beatUnit: Int,
    val bpmBasis: String,
    val subdivision: Int,
    val accentFirst: Boolean,
    val sound: String,
    val instrumentId: String?,
    val archivedAt: Long?,
    val updatedAt: Long,
    val rhythm: String? = null,
    val accents: String? = null,
    val favorite: Boolean = false,
    val sections: String? = null
)

@Serializable
data class BackupSongFolder(
    val id: String,
    val name: String,
    val memo: String? = null,
    val sortOrder: Int = 0,
    val archivedAt: Long? = null,
    val updatedAt: Long = 0
)

@Serializable
data class BackupSongFolderItem(
    val id: String,
    val folderId: String,
    val songId: String,
    val sortOrder: Int = 0,
    val updatedAt: Long = 0
)

@Serializable
data class BackupBook(
    val id: String,
    val title: String,
    val author: String? = null,
    val memo: String? = null,
    val instrumentId: String? = null,
    val archivedAt: Long? = null,
    val updatedAt: Long = 0
)

@Serializable
data class BackupBookChapter(
    val id: String,
    val bookId: String,
    val number: Int,
    val name: String? = null,
    val doneAt: Long? = null,
    val archivedAt: Long? = null,
    val updatedAt: Long = 0,
    val sectionId: String? = null
)

@Serializable
data class BackupBookSection(
    val id: String,
    val bookId: String,
    val name: String,
    val sortOrder: Int = 0,
    val archivedAt: Long? = null,
    val updatedAt: Long = 0
)

@Serializable
data class BackupItemCategory(
    val id: String,
    val name: String,
    val sortOrder: Int,
    val kind: String,
    val updatedAt: Long,
    val archivedAt: Long?
)

@Serializable
data class BackupPracticeItem(
    val id: String,
    val categoryId: String,
    val name: String,
    val type: String,
    val defaultTargets: List<Int>,
    val restSeconds: Int,
    val memo: String?,
    val songId: String?,
    val xpPerRep: Int,
    val lastBpm: Int?,
    val lastBeats: Int?,
    val lastSubdivision: Int?,
    val lastSound: String?,
    val archivedAt: Long?,
    val updatedAt: Long,
    val lastBeatUnit: Int? = null,
    val lastRhythm: String? = null,
    val lastAccents: String? = null,
    val bookId: String? = null,
    val sectionId: String? = null
)

@Serializable
data class BackupRoutine(
    val id: String,
    val name: String,
    val folder: String?,
    val favorite: Boolean,
    val instrumentId: String?,
    val sortOrder: Int,
    val archivedAt: Long?,
    val updatedAt: Long
)

@Serializable
data class BackupRoutineItem(
    val id: String,
    val routineId: String,
    val itemId: String,
    val sortOrder: Int,
    val targets: List<Int>,
    val restSeconds: Int,
    val updatedAt: Long
)

@Serializable
data class BackupSession(
    val id: String,
    val instrumentId: String,
    val routineId: String?,
    val startedAt: Long,
    val endedAt: Long?,
    val activeSeconds: Int,
    val status: String,
    val source: String,
    val routineCompleted: Boolean,
    val memo: String?,
    val updatedAt: Long
)

@Serializable
data class BackupSessionItem(
    val id: String,
    val sessionId: String,
    val itemId: String,
    val sortOrder: Int,
    val activeSeconds: Int,
    val metroBpm: Int?,
    val metroBeats: Int?,
    val metroSubdivision: Int?,
    val memo: String?,
    val restSeconds: Int,
    val updatedAt: Long,
    val metroBeatUnit: Int? = null,
    val metroRhythm: String? = null,
    val metroAccents: String? = null,
    val chapterId: String? = null
)

@Serializable
data class BackupItemNote(
    val id: String,
    val itemId: String,
    val sessionItemId: String? = null,
    val body: String,
    val createdAt: Long,
    val pinnedAt: Long? = null,
    val updatedAt: Long
)

@Serializable
data class BackupSetLog(
    val id: String,
    val sessionItemId: String,
    val setIndex: Int,
    val target: Int,
    val actual: Int,
    val bpm: Int?,
    val doneAt: Long?,
    val updatedAt: Long,
    val timerRemainingMs: Long? = null,
    val chapterId: String? = null
)

@Serializable
data class BackupAchievement(
    val id: String,
    val type: String,
    val refId: String?,
    val achievedAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupActiveSession(
    val id: String,
    val sessionId: String,
    val currentItemIndex: Int,
    val restEndsAt: Long?,
    val pausedAt: Long?,
    val pausedTotalMs: Long,
    val itemStartedAt: Long,
    val setTimerSetId: String?,
    val setTimerEndsAt: Long?,
    val updatedAt: Long
)
