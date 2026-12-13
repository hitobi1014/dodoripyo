package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.ItemCategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemCategoryDao {
    @Insert
    suspend fun insert(itemCategory: ItemCategoryEntity)

    @Update
    suspend fun update(itemCategory: ItemCategoryEntity)

    @Query("SELECT * FROM item_category ORDER BY sort_order")
    fun observeAll(): Flow<List<ItemCategoryEntity>>

    @Query("SELECT * FROM item_category WHERE id = :id")
    fun observeById(id: String): Flow<ItemCategoryEntity?>

    @Query("DELETE FROM item_category WHERE id = :id")
    suspend fun deleteById(id: String)
}
