package com.dodoripyo.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.core.database.entity.CategoryKind
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DefaultDataInitializerTest : DaoTest() {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun TestScope.createDataStore() = PreferenceDataStoreFactory.create(scope = backgroundScope) {
        File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
    }

    private fun initializer(settings: SettingsRepository) =
        DefaultDataInitializer(context, db.itemCategoryDao(), settings)

    private suspend fun categories() = db.itemCategoryDao().observeAll().first()

    @Test
    fun createsSongAndBasicsCategoriesOnly() = runTest {
        initializer(SettingsRepository(createDataStore())).initialize()

        assertEquals(listOf("곡", "기본기"), categories().map { it.name })
        assertEquals(listOf(CategoryKind.SONG, CategoryKind.CUSTOM), categories().map { it.kind })
        assertEquals(emptyList<Any>(), db.instrumentDao().observeActive().first())
    }

    @Test
    fun runningTwiceDoesNotDuplicate() = runTest {
        val initializer = initializer(SettingsRepository(createDataStore()))

        initializer.initialize()
        initializer.initialize()

        assertEquals(2, categories().size)
    }

    @Test
    fun lostFlagDoesNotDuplicate() = runTest {
        val dataStore = createDataStore()
        val initializer = initializer(SettingsRepository(dataStore))

        initializer.initialize()
        dataStore.edit { it.clear() }
        initializer.initialize()

        assertEquals(2, categories().size)
    }

    @Test
    fun deletedCategoryIsNotRecreatedAfterInitialization() = runTest {
        val initializer = initializer(SettingsRepository(createDataStore()))

        initializer.initialize()
        db.itemCategoryDao().deleteById(DefaultDataInitializer.BASICS_CATEGORY_ID)
        initializer.initialize()

        assertEquals(listOf("곡"), categories().map { it.name })
    }
}
