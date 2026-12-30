package com.dodoripyo.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.domain.model.BpmBasis
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.TempoSection
import com.dodoripyo.app.domain.model.legacyAccents
import com.dodoripyo.app.domain.model.withSections
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SongRepositoryTest : DaoTest() {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun TestScope.repository(): SongRepository {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
        }
        val initializer = DefaultDataInitializer(context, db.itemCategoryDao(), SettingsRepository(dataStore))
        return SongRepository(db, initializer)
    }

    private val draft = Song(
        title = " 캐논 ",
        composer = "파헬벨",
        memo = "",
        bpm = 70,
        targetBpm = 76,
        beatsPerBar = 6,
        beatUnit = 8,
        bpmBasis = BpmBasis.DOTTED,
        rhythm = Rhythm.EIGHTH,
        accents = legacyAccents(6, false),
        sound = ClickSound.WOOD
    )

    private suspend fun item(songId: String) = db.practiceItemDao().observeBySongId(songId).first()

    @Test
    fun savedSongIsReadBack() = runTest {
        val repository = repository()

        val id = repository.save(draft)

        val saved = repository.observeSongs().first().single()
        assertEquals(draft.copy(id = id, title = "캐논", memo = null, updatedAt = saved.updatedAt), saved)
    }

    @Test
    fun newSongCreatesPracticeItemInSongCategory() = runTest {
        val id = repository().save(draft)

        val item = item(id)
        assertEquals("캐논", item?.name)
        assertEquals(DefaultDataInitializer.SONG_CATEGORY_ID, item?.categoryId)
        assertEquals(listOf(1), item?.defaultTargets)
        assertEquals(1, db.practiceItemDao().observeActive().first().size)
    }

    @Test
    fun updatingSongRenamesItemWithoutDuplicating() = runTest {
        val repository = repository()
        val id = repository.save(draft)

        repository.save(draft.copy(id = id, title = "캐논 변주곡", bpm = 72))

        assertEquals(72, repository.observeSong(id).first()?.bpm)
        assertEquals("캐논 변주곡", item(id)?.name)
        assertEquals(1, db.practiceItemDao().observeActive().first().size)
    }

    @Test
    fun archiveHidesSongAndItemAndUnarchiveRestoresThem() = runTest {
        val repository = repository()
        val id = repository.save(draft)

        repository.archive(id)
        assertEquals(emptyList<Song>(), repository.observeSongs().first())
        assertEquals(id, repository.observeArchivedSongs().first().single().id)
        assertNotNull(item(id)?.archivedAt)

        repository.unarchive(id)
        assertEquals(id, repository.observeSongs().first().single().id)
        assertEquals(emptyList<Song>(), repository.observeArchivedSongs().first())
        assertNull(item(id)?.archivedAt)
    }

    @Test
    fun sectionsAreReadBackAndCleared() = runTest {
        val repository = repository()
        val sections = listOf(TempoSection(2, 100, Rhythm.EIGHTH), TempoSection(8, 80, Rhythm.TRIPLET))
        val id = repository.save(draft.withSections(sections))

        val saved = checkNotNull(repository.observeSong(id).first())
        assertEquals(sections, saved.sections)
        assertEquals(100, saved.bpm)

        repository.save(saved.withSections(emptyList()))
        assertTrue(checkNotNull(repository.observeSong(id).first()).sections.isEmpty())
    }

    @Test
    fun favoriteSurvivesEditAndArchive() = runTest {
        val repository = repository()
        val id = repository.save(draft)
        suspend fun song() = requireNotNull(repository.observeSong(id).first())
        assertFalse(song().favorite)

        repository.setFavorite(id, true)
        assertTrue(song().favorite)

        repository.save(song().copy(bpm = 80))
        assertTrue(song().favorite)

        repository.archive(id)
        repository.unarchive(id)
        assertTrue(repository.observeSongs().first().single().favorite)

        repository.setFavorite(id, false)
        assertFalse(song().favorite)
    }

    @Test
    fun songIsNotSavedWhenItemInsertFails() = runTest {
        val repository = repository()
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail_item BEFORE INSERT ON practice_item BEGIN SELECT RAISE(ABORT, 'fail'); END"
        )

        val result = runCatching { repository.save(draft) }

        assertTrue(result.isFailure)
        assertEquals(emptyList<Song>(), repository.observeSongs().first())
    }
}
