package com.adeelit.pdf.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PdfHistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entity: PdfHistoryEntity)

    @Query("SELECT * FROM pdf_history ORDER BY timestamp DESC")
    fun getAllHistoryFlow(): Flow<List<PdfHistoryEntity>>

    @Query("SELECT * FROM pdf_history WHERE id = :id")
    suspend fun getById(id: String): PdfHistoryEntity?

    @Query("SELECT * FROM pdf_history WHERE fileUri = :fileUri LIMIT 1")
    suspend fun getByFileUri(fileUri: String): PdfHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfAbsent(entities: List<PdfHistoryEntity>)

    @Query("SELECT * FROM pdf_history WHERE syncStatus = 'PENDING_UPLOAD' OR syncStatus = 'LOCAL_ONLY'")
    fun getPendingSyncItemsFlow(): Flow<List<PdfHistoryEntity>>

    @Query("SELECT * FROM pdf_history WHERE syncStatus = 'PENDING_UPLOAD' OR syncStatus = 'LOCAL_ONLY'")
    suspend fun getPendingSyncItems(): List<PdfHistoryEntity>

    @Query("SELECT COUNT(*) FROM pdf_history WHERE syncStatus = 'PENDING_UPLOAD' OR syncStatus = 'LOCAL_ONLY'")
    fun pendingCountFlow(): Flow<Int>

    @Query("SELECT id FROM pdf_history")
    suspend fun getAllIds(): List<String>

    @Query("UPDATE pdf_history SET syncStatus = :syncStatus, remoteId = COALESCE(:remoteId, remoteId), cloudUrl = COALESCE(:cloudUrl, cloudUrl), lastSyncedAt = :lastSyncedAt WHERE id = :id")
    suspend fun updateSyncStatus(id: String, syncStatus: String, remoteId: String?, cloudUrl: String?, lastSyncedAt: Long = System.currentTimeMillis())

    /** A renamed file has to be backed up again, so it goes back to "waiting for upload". */
    @Query("UPDATE pdf_history SET fileName = :newName, filePath = :newPath, fileUri = :newUri, syncStatus = 'PENDING_UPLOAD' WHERE id = :id")
    suspend fun updateFileNameAndPath(id: String, newName: String, newPath: String, newUri: String)

    @Query("UPDATE pdf_history SET fileName = :newName, filePath = :newPath, fileUri = :newUri, fileSize = :fileSize, pageCount = :pageCount WHERE id = :id")
    suspend fun updateFileDetails(id: String, newName: String, newPath: String, newUri: String, fileSize: Long, pageCount: Int)

    @Query("DELETE FROM pdf_history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pdf_history")
    suspend fun clearAll()
}
