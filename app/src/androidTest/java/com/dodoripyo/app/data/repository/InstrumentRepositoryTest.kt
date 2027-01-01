package com.dodoripyo.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.core.database.book
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.entity.ItemNoteEntity
import com.dodoripyo.app.core.database.entity.SessionStatus
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.routine
import com.dodoripyo.app.core.database.session
import com.dodoripyo.app.core.database.sessionItem
import com.dodoripyo.app.core.database.song
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.InstrumentKey
import com.dodoripyo.app.domain.model.InstrumentUsage
import com.dodoripyo.app.domain.model.NewInstrument
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InstrumentRepositoryTest : DaoTest() {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun TestScope.repository(): InstrumentRepository {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
        }
        return InstrumentRepository(db, SettingsRepository(dataStore))
    }

    private val trumpet = NewInstrument("트럼펫", 1, InstrumentKey.B_FLAT)

    private suspend fun InstrumentRepository.defaultId() = observeDefaultInstrumentId().first()

    private suspend fun InstrumentRepository.names() = observeInstruments().first().map { it.name }

    @Test
    fun addAndUpdate() = runTest {
        val repository = repository()
        val id = repository.add(" 피아노 ", 1)

        repository.update(id, "그랜드 피아노", 2, InstrumentKey.C)

        assertEquals(listOf(Instrument(id, "그랜드 피아노", 2, InstrumentKey.C)), repository.observeInstruments().first())
    }

    @Test
    fun sameNameWithAnotherKeyIsAnotherInstrument() = runTest {
        val repository = repository()
        val bFlat = repository.addOrRestore(trumpet)

        assertEquals(bFlat, repository.addOrRestore(trumpet))
        repository.addOrRestore(trumpet.copy(key = InstrumentKey.C, keyByName = InstrumentKey.B_FLAT))

        val keys = repository.observeInstruments().first().map { it.key }
        assertEquals(setOf(InstrumentKey.B_FLAT, InstrumentKey.C), keys.toSet())
    }

    @Test
    fun instrumentWithoutKeyIsFoundByKeyOfItsName() = runTest {
        val repository = repository()
        val old = repository.add("트럼펫", 1)

        assertEquals(old, repository.addOrRestore(trumpet))
    }

    @Test
    fun tunerKeyPickedByHandIsForgottenWhenDefaultOrItsKeyChanges() = runTest {
        val settings = emptySettings
        val repository = InstrumentRepository(db, settings)
        val first = repository.add("트럼펫", 1, InstrumentKey.B_FLAT)
        val second = repository.add("호른", 2, InstrumentKey.F)
        suspend fun pickedAfter(change: suspend () -> Unit): InstrumentKey? {
            settings.setTunerKey(InstrumentKey.G)
            change()
            return settings.settings.first().tunerKey
        }

        assertEquals(InstrumentKey.G, pickedAfter { repository.update(second, "호른", 2, InstrumentKey.B_FLAT) })
        assertEquals(InstrumentKey.G, pickedAfter { repository.update(first, "내 트럼펫", 3, InstrumentKey.B_FLAT) })
        assertEquals(null, pickedAfter { repository.update(first, "내 트럼펫", 3, InstrumentKey.C) })
        assertEquals(InstrumentKey.G, pickedAfter { repository.setDefault(first) })
        assertEquals(null, pickedAfter { repository.setDefault(second) })
    }

    @Test
    fun onlyFirstInstrumentBecomesDefaultAutomatically() = runTest {
        val repository = repository()
        assertNull(repository.defaultId())

        val first = repository.add("피아노", 1)
        repository.add("기타", 2)

        assertEquals(first, repository.defaultId())
    }

    @Test
    fun archivingDefaultMovesItToRemainingInstrument() = runTest {
        val repository = repository()
        val piano = repository.add("피아노", 1)
        val guitar = repository.add("기타", 2)

        repository.archive(piano)

        assertEquals(guitar, repository.defaultId())
        assertEquals(listOf("기타"), repository.names())
        assertEquals(piano, repository.observeArchivedInstruments().first().single().id)
    }

    @Test
    fun archivingOtherInstrumentKeepsDefault() = runTest {
        val repository = repository()
        val piano = repository.add("피아노", 1)
        val guitar = repository.add("기타", 2)

        repository.archive(guitar)

        assertEquals(piano, repository.defaultId())
    }

    @Test
    fun archivingLastClearsDefaultAndUnarchiveRestoresIt() = runTest {
        val repository = repository()
        val piano = repository.add("피아노", 1)

        repository.archive(piano)
        assertNull(repository.defaultId())

        repository.unarchive(piano)
        assertEquals(piano, repository.defaultId())
        assertEquals(listOf("피아노"), repository.names())
    }

    @Test
    fun defaultCanBeChanged() = runTest {
        val repository = repository()
        repository.add("피아노", 1)
        val guitar = repository.add("기타", 2)

        repository.setDefault(guitar)

        assertEquals(guitar, repository.defaultId())
    }

    @Test
    fun deletingRemovesItsRecordsAndKeepsSongsBooksAndRoutines() = runTest {
        val repository = repository()
        db.instrumentDao().insert(instrument("piano"))
        db.instrumentDao().insert(instrument("guitar"))
        repository.setDefault("piano")
        db.songDao().insert(song("song").copy(instrumentId = "piano"))
        db.routineDao().insert(routine("routine").copy(instrumentId = "piano"))
        db.bookDao().insert(book("book").copy(instrumentId = "piano"))
        val done = session("mine").copy(instrumentId = "piano", status = SessionStatus.DONE, activeSeconds = 600)
        db.practiceSessionDao().insert(done)
        db.practiceSessionDao().insert(done.copy(id = "other", instrumentId = "guitar"))
        db.itemCategoryDao().insert(category())
        db.practiceItemDao().insert(practiceItem())
        listOf("mine", "other").forEach {
            db.sessionItemDao().insert(sessionItem(it).copy(sessionId = it))
            db.itemNoteDao().insert(
                ItemNoteEntity(it, "item", sessionItemId = it, body = it, createdAt = 1, updatedAt = 1)
            )
        }
        assertEquals(InstrumentUsage(1, 10, false), repository.usage("piano"))

        assertTrue(repository.delete("piano"))

        assertEquals(listOf("guitar"), repository.observeInstruments().first().map { it.id })
        assertEquals("guitar", repository.defaultId())
        assertEquals(listOf("other"), db.practiceSessionDao().observeAll().first().map { it.id })
        // 그 악기로 연습하며 쓴 메모도 함께 사라진다.
        assertEquals(listOf("other"), db.itemNoteDao().observeWrittenInSessions().first().map { it.id })
        assertNull(db.songDao().observeActive().first().single().instrumentId)
        assertNull(db.routineDao().observeById("routine").first()?.instrumentId)
        assertNull(db.bookDao().observeById("book").first()?.instrumentId)
    }

    @Test
    fun archivedInstrumentCanBeDeleted() = runTest {
        val repository = repository()
        val piano = repository.add("피아노", 1)
        repository.archive(piano)

        assertTrue(repository.delete(piano))

        assertEquals(emptyList<Instrument>(), repository.observeArchivedInstruments().first())
    }

    @Test
    fun instrumentInPracticeIsNotDeleted() = runTest {
        val repository = repository()
        val piano = repository.add("피아노", 1)
        db.practiceSessionDao().insert(session().copy(instrumentId = piano))

        assertTrue(repository.usage(piano).isPracticing)
        assertFalse(repository.delete(piano))

        assertEquals(listOf("피아노"), repository.names())
    }
}
