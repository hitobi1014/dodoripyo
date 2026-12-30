package com.dodoripyo.app.data.repository

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.core.database.song
import com.dodoripyo.app.core.database.songFolderItem
import com.dodoripyo.app.domain.model.SongFolder
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SongFolderRepositoryTest : DaoTest() {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun TestScope.songRepository(): SongRepository {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
        }
        return SongRepository(
            db,
            DefaultDataInitializer(context, db.itemCategoryDao(), SettingsRepository(dataStore))
        )
    }

    private suspend fun insertSongs() = listOf("a", "b", "c").forEach { db.songDao().insert(song(it)) }

    private suspend fun SongFolderRepository.songIds(id: String) =
        requireNotNull(observeFolder(id).first()).songs.map { it.id }

    @Test
    fun foldersKeepCreationOrderAndEditKeepsSongs() = runTest {
        insertSongs()
        val repository = SongFolderRepository(db, songRepository())
        val spring = repository.save(SongFolder(name = " 봄 연주회 ", memo = " "))
        val autumn = repository.save(SongFolder(name = "가을 연주회"))
        repository.addSongs(spring, listOf("b", "a"))

        repository.save(SongFolder(id = spring, name = "봄 정기 연주회", memo = "3월"))

        val folders = repository.observeFolders().first()
        assertEquals(listOf(spring, autumn), folders.map { it.id })
        assertEquals("봄 정기 연주회" to "3월", folders.first().name to folders.first().memo)
        assertNull(folders.last().memo)
        assertEquals(listOf("b", "a"), repository.songIds(spring))
    }

    @Test
    fun addSongsAppendsInOrderAndSkipsDuplicates() = runTest {
        insertSongs()
        val repository = SongFolderRepository(db, songRepository())
        val id = repository.save(SongFolder(name = "봄"))

        repository.addSongs(id, listOf("c"))
        repository.addSongs(id, listOf("b", "c", "a"))

        assertEquals(listOf("c", "b", "a"), repository.songIds(id))
    }

    @Test
    fun removingFromOneFolderKeepsTheOther() = runTest {
        insertSongs()
        val repository = SongFolderRepository(db, songRepository())
        val spring = repository.save(SongFolder(name = "봄"))
        val autumn = repository.save(SongFolder(name = "가을"))
        repository.addSongs(spring, listOf("a", "b"))
        repository.addSongs(autumn, listOf("a"))

        repository.removeSong(spring, "a")

        assertEquals(listOf("b"), repository.songIds(spring))
        assertEquals(listOf("a"), repository.songIds(autumn))
        assertEquals(3, db.songDao().observeActive().first().size)
    }

    @Test
    fun archivedSongReturnsToItsPlaceAfterReorder() = runTest {
        insertSongs()
        val songs = songRepository()
        val repository = SongFolderRepository(db, songs)
        val id = repository.save(SongFolder(name = "봄"))
        repository.addSongs(id, listOf("a", "b", "c"))

        songs.archive("b")
        assertEquals(listOf("a", "c"), repository.songIds(id))
        repository.reorder(id, listOf("c", "a"))
        songs.unarchive("b")

        assertEquals(listOf("c", "b", "a"), repository.songIds(id))
    }

    @Test
    fun archivingFolderKeepsSongsAndCanBeUndone() = runTest {
        insertSongs()
        val repository = SongFolderRepository(db, songRepository())
        val id = repository.save(SongFolder(name = "봄"))
        repository.addSongs(id, listOf("a"))

        repository.archive(id)
        assertEquals(emptyList<SongFolder>(), repository.observeFolders().first())
        assertEquals(id, repository.observeArchivedFolders().first().single().id)
        assertEquals(3, db.songDao().observeActive().first().size)

        repository.unarchive(id)
        assertEquals(listOf("a"), repository.observeFolders().first().single().songs.map { it.id })
    }

    @Test
    fun setFoldersChangesOnlyActiveFolders() = runTest {
        insertSongs()
        val repository = SongFolderRepository(db, songRepository())
        val spring = repository.save(SongFolder(name = "봄"))
        val autumn = repository.save(SongFolder(name = "가을"))
        val old = repository.save(SongFolder(name = "작년"))
        repository.addSongs(spring, listOf("a"))
        repository.addSongs(autumn, listOf("b"))
        repository.addSongs(old, listOf("a"))
        repository.archive(old)

        repository.setFolders("a", setOf(autumn))

        assertEquals(setOf(autumn, old), repository.folderIdsOf("a"))
        assertEquals(listOf("b", "a"), repository.songIds(autumn))
    }

    @Test
    fun sameSongCannotBeInsertedTwice() = runTest {
        insertSongs()
        val repository = SongFolderRepository(db, songRepository())
        val id = repository.save(SongFolder(name = "봄"))
        repository.addSongs(id, listOf("a"))

        val result = runCatching { db.songFolderDao().insertItems(listOf(songFolderItem("x", id, "a", 1))) }

        assertTrue(result.exceptionOrNull() is SQLiteConstraintException)
    }
}
