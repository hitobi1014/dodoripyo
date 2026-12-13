package com.dodoripyo.app.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Before

/** 테스트마다 새 인메모리 DB를 만든다. 외래키 검사는 Room이 켜 둔다. */
abstract class DaoTest {
    protected lateinit var db: AppDatabase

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
