package com.adeelit.pdf.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A file that was removed from this phone's list (moved to Recently Deleted, cleaned up or removed)
 * and whose backed-up copy of the list entry still has to be marked as deleted in the cloud.
 *
 * Without this record the next backup would bring the entry back from the cloud.
 */
@Entity(tableName = "cloud_deletions")
data class CloudDeletionEntity(
    @PrimaryKey val id: String,
    val deletedAt: Long = System.currentTimeMillis()
)
