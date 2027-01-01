package com.dodoripyo.app.core.database

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dodoripyo.app.data.repository.SettingsRepository
import java.io.File
import java.util.UUID
import org.junit.After
import org.junit.Before

/** 비어 있는 새 설정. */
fun createEmptySettings(): SettingsRepository {
    val context = ApplicationProvider.getApplicationContext<Context>()
    return SettingsRepository(
        PreferenceDataStoreFactory.create { File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb") }
    )
}

/** 테스트마다 새 인메모리 DB를 만든다. 외래키 검사는 Room이 켜 둔다. */
abstract class DaoTest {
    protected lateinit var db: AppDatabase

    protected val emptySettings by lazy { createEmptySettings() }

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    /** DAO에는 사용자 데이터 삭제가 없어서, CASCADE 검증은 SQL로 직접 지운다. */
    protected fun hardDelete(table: String, id: String) {
        db.openHelper.writableDatabase.execSQL("DELETE FROM $table WHERE id = ?", arrayOf<Any>(id))
    }
}
