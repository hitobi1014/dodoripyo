package com.dodoripyo.app.data.repository

import androidx.room.withTransaction
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.SongFolderEntity
import com.dodoripyo.app.core.database.entity.SongFolderItemEntity
import com.dodoripyo.app.domain.model.SongFolder
import com.dodoripyo.app.domain.model.mergeOrder
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** 곡 폴더 저장소. 곡 하나를 여러 폴더에 담을 수 있고, 빼거나 폴더를 보관해도 곡은 남는다. */
class SongFolderRepository @Inject constructor(private val database: AppDatabase, songRepository: SongRepository) {
    private val dao = database.songFolderDao()

    // 보관한 곡은 폴더에서 숨기지만 자리는 남아, 보관을 취소하면 그대로 돌아온다.
    private val allFolders: Flow<List<SongFolder>> = combine(
        dao.observeAll(),
        dao.observeAllItems(),
        songRepository.observeSongs()
    ) { folders, items, songs ->
        val songsById = songs.associateBy { it.id }
        val byFolder = items.groupBy { it.folderId }
        folders.map { folder ->
            SongFolder(
                id = folder.id,
                name = folder.name,
                memo = folder.memo,
                songs = byFolder[folder.id].orEmpty().mapNotNull { songsById[it.songId] },
                archivedAt = folder.archivedAt
            )
        }
    }

    /** 보관하지 않은 폴더를 만든 순서로. */
    fun observeFolders(): Flow<List<SongFolder>> = allFolders.map { list -> list.filter { it.archivedAt == null } }

    fun observeArchivedFolders(): Flow<List<SongFolder>> =
        allFolders.map { list -> list.filter { it.archivedAt != null } }

    fun observeFolder(id: String): Flow<SongFolder?> = allFolders.map { list -> list.firstOrNull { it.id == id } }

    /** 새 폴더면 만들고 아니면 이름과 메모를 고친다. 담긴 곡은 건드리지 않는다. 폴더의 id를 돌려준다. */
    suspend fun save(folder: SongFolder): String = database.withTransaction {
        val now = System.currentTimeMillis()
        val current = if (folder.id.isEmpty()) null else dao.getById(folder.id)
        val entity = SongFolderEntity(
            id = current?.id ?: UUID.randomUUID().toString(),
            name = folder.name.trim(),
            memo = folder.memo?.trim()?.ifEmpty { null },
            sortOrder = current?.sortOrder ?: (dao.maxSortOrder() + 1),
            archivedAt = current?.archivedAt,
            updatedAt = now
        )
        if (current == null) dao.insert(entity) else dao.update(entity)
        entity.id
    }

    suspend fun archive(id: String) = setArchivedAt(id, isArchived = true)

    suspend fun unarchive(id: String) = setArchivedAt(id, isArchived = false)

    /** 받은 순서대로 맨 뒤에 담는다. 이미 담긴 곡은 건너뛴다. */
    suspend fun addSongs(folderId: String, songIds: List<String>) = database.withTransaction {
        val items = dao.getItems(folderId)
        val existing = items.map { it.songId }.toSet()
        val start = (items.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val now = System.currentTimeMillis()
        dao.insertItems(
            songIds.distinct().filterNot { it in existing }.mapIndexed { index, songId ->
                SongFolderItemEntity(UUID.randomUUID().toString(), folderId, songId, start + index, now)
            }
        )
    }

    suspend fun removeSong(folderId: String, songId: String) = dao.deleteItem(folderId, songId)

    /** [songIds]는 화면에 보이는 곡의 새 순서다. */
    suspend fun reorder(folderId: String, songIds: List<String>) = database.withTransaction {
        val items = dao.getItems(folderId)
        val bySong = items.associateBy { it.songId }
        val now = System.currentTimeMillis()
        val changed = mergeOrder(items.map { it.songId }, songIds).mapIndexedNotNull { index, songId ->
            bySong[songId]?.takeIf { it.sortOrder != index }?.copy(sortOrder = index, updatedAt = now)
        }
        dao.updateItems(changed)
    }

    /** 이 곡이 담긴 폴더의 id. 보관한 폴더도 들어 있다. */
    suspend fun folderIdsOf(songId: String): Set<String> = dao.getFolderIds(songId).toSet()

    /** 이 곡이 담긴 폴더를 [folderIds]로 바꾼다. 고를 수 없는 보관한 폴더는 그대로 둔다. */
    suspend fun setFolders(songId: String, folderIds: Set<String>) = database.withTransaction {
        val current = folderIdsOf(songId)
        dao.getActiveIds().forEach { id ->
            when {
                id in folderIds && id !in current -> addSongs(id, listOf(songId))
                id !in folderIds && id in current -> removeSong(id, songId)
            }
        }
    }

    private suspend fun setArchivedAt(id: String, isArchived: Boolean) = database.withTransaction {
        val folder = dao.getById(id) ?: return@withTransaction
        val now = System.currentTimeMillis()
        dao.update(folder.copy(archivedAt = now.takeIf { isArchived }, updatedAt = now))
    }
}
