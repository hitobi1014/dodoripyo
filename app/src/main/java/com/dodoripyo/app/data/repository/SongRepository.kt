package com.dodoripyo.app.data.repository

import androidx.room.withTransaction
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.BpmBasis as EntityBpmBasis
import com.dodoripyo.app.core.database.entity.ClickSound as EntityClickSound
import com.dodoripyo.app.core.database.entity.PracticeItemEntity
import com.dodoripyo.app.core.database.entity.PracticeItemType
import com.dodoripyo.app.core.database.entity.SongEntity
import com.dodoripyo.app.domain.model.BeatAccent
import com.dodoripyo.app.domain.model.BpmBasis
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.canonicalAccents
import com.dodoripyo.app.domain.model.decodeAccents
import com.dodoripyo.app.domain.model.decodeSections
import com.dodoripyo.app.domain.model.encodeAccents
import com.dodoripyo.app.domain.model.encodeSections
import com.dodoripyo.app.domain.model.legacyAccents
import com.dodoripyo.app.domain.model.resolveAccents
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * 곡 저장소. 곡을 만들면 곡 카테고리의 연습 항목이 함께 생기고(Q27),
 * 제목 변경·보관·보관 취소도 그 항목에 같이 반영한다.
 */
class SongRepository @Inject constructor(
    private val database: AppDatabase,
    private val defaultData: DefaultDataInitializer
) {
    private val songDao = database.songDao()
    private val itemDao = database.practiceItemDao()

    /** 보관하지 않은 곡. */
    fun observeSongs(): Flow<List<Song>> = songDao.observeActive().map { list -> list.map { it.toSong() } }

    fun observeArchivedSongs(): Flow<List<Song>> = songDao.observeArchived().map { list -> list.map { it.toSong() } }

    fun observeSong(id: String): Flow<Song?> = songDao.observeById(id).map { it?.toSong() }

    /** 새 곡이면 만들고 아니면 고친다. 저장한 곡의 id를 돌려준다. */
    suspend fun save(song: Song): String = database.withTransaction {
        val now = System.currentTimeMillis()
        val isNew = song.id.isEmpty()
        val id = if (isNew) UUID.randomUUID().toString() else song.id
        val entity = song.copy(id = id, title = song.title.trim(), updatedAt = now).toEntity()
        if (isNew) songDao.insert(entity) else songDao.update(entity)
        syncPracticeItem(entity, now)
        id
    }

    suspend fun archive(id: String) = database.withTransaction {
        val now = System.currentTimeMillis()
        songDao.archive(id, now)
        itemDao.observeBySongId(id).first()?.let { itemDao.archive(it.id, now) }
    }

    suspend fun unarchive(id: String) = database.withTransaction {
        val now = System.currentTimeMillis()
        songDao.unarchive(id, now)
        itemDao.observeBySongId(id).first()?.let { itemDao.unarchive(it.id, now) }
    }

    suspend fun setFavorite(id: String, favorite: Boolean) =
        songDao.setFavorite(id, favorite, System.currentTimeMillis())

    private suspend fun syncPracticeItem(song: SongEntity, now: Long) {
        val item = itemDao.observeBySongId(song.id).first()
        if (item != null) {
            if (item.name != song.title) itemDao.update(item.copy(name = song.title, updatedAt = now))
            return
        }
        itemDao.insert(
            PracticeItemEntity(
                id = UUID.randomUUID().toString(),
                categoryId = defaultData.ensureSongCategory(),
                name = song.title,
                type = PracticeItemType.REPS,
                defaultTargets = listOf(1),
                restSeconds = DEFAULT_REST_SECONDS,
                memo = null,
                songId = song.id,
                xpPerRep = 1,
                lastBpm = null,
                lastBeats = null,
                lastSubdivision = null,
                lastSound = null,
                archivedAt = song.archivedAt,
                updatedAt = now
            )
        )
    }

    private fun SongEntity.toSong() = Song(
        id = id,
        title = title,
        composer = composer,
        memo = memo,
        bpm = bpm,
        targetBpm = targetBpm,
        beatsPerBar = beatsPerBar,
        beatUnit = beatUnit,
        bpmBasis = BpmBasis.valueOf(bpmBasis.name),
        rhythm = Rhythm.of(rhythm, subdivision),
        accents = canonicalAccents(
            decodeAccents(accents) ?: legacyAccents(beatsPerBar, accentFirst),
            beatsPerBar,
            beatUnit
        ),
        sound = ClickSound.valueOf(sound.name),
        instrumentId = instrumentId,
        favorite = favorite,
        sections = decodeSections(sections),
        updatedAt = updatedAt,
        archivedAt = archivedAt
    )

    private fun Song.toEntity() = SongEntity(
        id = id,
        title = title,
        composer = composer?.trim()?.ifEmpty { null },
        memo = memo?.trim()?.ifEmpty { null },
        bpm = bpm,
        targetBpm = targetBpm,
        beatsPerBar = beatsPerBar,
        beatUnit = beatUnit,
        bpmBasis = EntityBpmBasis.valueOf(bpmBasis.name),
        subdivision = rhythm.split,
        accentFirst = resolveAccents(accents, beatsPerBar, beatUnit).first() == BeatAccent.ACCENT,
        rhythm = rhythm.name,
        accents = encodeAccents(resolveAccents(accents, beatsPerBar, beatUnit)),
        sound = EntityClickSound.valueOf(sound.name),
        instrumentId = instrumentId,
        archivedAt = archivedAt,
        updatedAt = updatedAt,
        favorite = favorite,
        sections = encodeSections(sections)
    )

    private companion object {
        const val DEFAULT_REST_SECONDS = 60
    }
}
