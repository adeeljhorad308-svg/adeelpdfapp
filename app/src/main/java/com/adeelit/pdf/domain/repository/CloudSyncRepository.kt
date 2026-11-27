package com.adeelit.pdf.domain.repository

import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import kotlinx.coroutines.flow.Flow

interface CloudSyncRepository {
    fun getPendingSyncItemsFlow(): Flow<List<PdfHistoryEntity>>
    suspend fun updateSyncStatus(
        id: String,
        syncStatus: String,
        remoteId: String? = null,
        cloudUrl: String? = null,
        lastSyncedAt: Long = System.currentTimeMillis()
    )
    suspend fun performFullSync(): Result<String>
}
