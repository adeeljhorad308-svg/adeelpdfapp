package com.adeelit.pdf.domain.repository

import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import kotlinx.coroutines.flow.Flow

interface CloudSyncRepository {

    fun getPendingSyncItemsFlow(): Flow<List<PdfHistoryEntity>>

    suspend fun updateSyncStatus(id: Long, syncStatus: String, remoteId: String? = null, cloudUrl: String? = null)

    suspend fun performFullSync(): Result<String>
}
