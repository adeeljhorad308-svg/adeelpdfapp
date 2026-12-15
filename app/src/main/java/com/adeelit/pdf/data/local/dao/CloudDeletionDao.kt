package com.adeelit.pdf.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.adeelit.pdf.data.local.entity.CloudDeletionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CloudDeletionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CloudDeletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<CloudDeletionEntity>)

    @Query("SELECT * FROM cloud_deletions")
    suspend fun getAll(): List<CloudDeletionEntity>

    @Query("SELECT COUNT(*) FROM cloud_deletions")
    fun countFlow(): Flow<Int>

    @Query("DELETE FROM cloud_deletions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM cloud_deletions WHERE id IN (:ids)")
    suspend fun deleteAll(ids: List<String>)
}
