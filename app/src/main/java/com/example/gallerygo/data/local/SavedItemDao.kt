package com.example.gallerygo.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for saved items.
 */
@Dao
interface SavedItemDao {
    @Query("SELECT * FROM saved_items ORDER BY timestamp DESC")
    fun getAllSavedItems(): Flow<List<SavedItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveItem(item: SavedItemEntity)

    @Delete
    suspend fun deleteItem(item: SavedItemEntity)

    @Query("SELECT * FROM saved_items WHERE id = :id")
    fun getSavedItemById(id: String): Flow<SavedItemEntity?>
}
