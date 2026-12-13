package com.dodoripyo.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.domain.model.Instrument
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InstrumentRepositoryTest : DaoTest() {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun TestScope.repository(): InstrumentRepository {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
        }
        return InstrumentRepository(db.instrumentDao(), SettingsRepository(dataStore))
    }

    private suspend fun InstrumentRepository.defaultId() = observeDefaultInstrumentId().first()

    private suspend fun InstrumentRepository.names() = observeInstruments().first().map { it.name }

    @Test
    fun addAndUpdate() = runTest {
        val repository = repository()
        val id = repository.add(" 피아노 ", 1)

        repository.update(id, "그랜드 피아노", 2)

        assertEquals(listOf(Instrument(id, "그랜드 피아노", 2)), repository.observeInstruments().first())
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
}
