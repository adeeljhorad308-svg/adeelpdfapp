package com.adeelit.pdf.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "pdf_history")
data class PdfHistoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val filePath: String,
    val fileUri: String,
    val toolTypeCode: String,
    val pageCount: Int,
    val fileSize: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val syncStatus: String = "LOCAL_ONLY",
    val cloudUrl: String? = null,
    val remoteId: String? = null,
    val lastSyncedAt: Long = 0L,
    val userId: String = "GUEST",
    val syncState: String = "LOCAL", // LOCAL, PENDING, SYNCED
    val remoteUpdatedAt: Long = 0L,
    val deviceId: String = ""
)
