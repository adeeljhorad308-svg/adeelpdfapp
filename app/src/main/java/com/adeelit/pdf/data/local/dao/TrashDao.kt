package com.adeelit.pdf.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.adeelit.pdf.data.local.entity.TrashEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrashDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrash(item: TrashEntity): Long

    @Query("SELECT * FROM trash_items ORDER BY deletedAt DESC")
    fun getAllTrashFlow(): Flow<List<TrashEntity>>

    @Query("SELECT * FROM trash_items WHERE expiresAt < :currentTime")
    suspend fun getExpiredItems(currentTime: Long): List<TrashEntity>

    @Query("SELECT uuid FROM trash_items WHERE uuid != ''")
    suspend fun getAllUuids(): List<String>

    @Query("DELETE FROM trash_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM trash_items")
    suspend fun clearAll()
}
