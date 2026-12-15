package com.adeelit.pdf.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.adeelit.pdf.data.local.dao.CloudDeletionDao
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.local.dao.TrashDao
import com.adeelit.pdf.data.local.entity.CloudDeletionEntity
import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import com.adeelit.pdf.data.local.entity.TrashEntity

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE pdf_history ADD COLUMN userId TEXT NOT NULL DEFAULT 'GUEST'")
        db.execSQL("ALTER TABLE pdf_history ADD COLUMN syncState TEXT NOT NULL DEFAULT 'LOCAL'")
        db.execSQL("ALTER TABLE pdf_history ADD COLUMN remoteUpdatedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE pdf_history ADD COLUMN deviceId TEXT NOT NULL DEFAULT ''")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE pdf_history_new (id TEXT PRIMARY KEY NOT NULL, fileName TEXT NOT NULL, filePath TEXT NOT NULL, fileUri TEXT NOT NULL, toolTypeCode TEXT NOT NULL, pageCount INTEGER NOT NULL, fileSize INTEGER NOT NULL, timestamp INTEGER NOT NULL, syncStatus TEXT NOT NULL, cloudUrl TEXT, remoteId TEXT, lastSyncedAt INTEGER NOT NULL, userId TEXT NOT NULL, syncState TEXT NOT NULL, remoteUpdatedAt INTEGER NOT NULL, deviceId TEXT NOT NULL)")
        db.execSQL("INSERT INTO pdf_history_new (id, fileName, filePath, fileUri, toolTypeCode, pageCount, fileSize, timestamp, syncStatus, cloudUrl, remoteId, lastSyncedAt, userId, syncState, remoteUpdatedAt, deviceId) SELECT CAST(id AS TEXT), fileName, filePath, fileUri, toolTypeCode, pageCount, fileSize, timestamp, syncStatus, cloudUrl, remoteId, lastSyncedAt, userId, syncState, remoteUpdatedAt, deviceId FROM pdf_history")
        db.execSQL("DROP TABLE pdf_history")
        db.execSQL("ALTER TABLE pdf_history_new RENAME TO pdf_history")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE trash_items ADD COLUMN fileUri TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE trash_items ADD COLUMN pageCount INTEGER NOT NULL DEFAULT 1")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS cloud_deletions (id TEXT NOT NULL, deletedAt INTEGER NOT NULL, PRIMARY KEY(id))")
        // Files already waiting in Recently Deleted must also be marked as deleted in the cloud backup.
        db.execSQL("INSERT OR IGNORE INTO cloud_deletions (id, deletedAt) SELECT uuid, deletedAt FROM trash_items WHERE uuid != ''")
        // An old backup bug brought deleted files back into the list while they were still in Recently Deleted.
        db.execSQL("DELETE FROM pdf_history WHERE id IN (SELECT uuid FROM trash_items WHERE uuid != '')")
    }
}

@Database(
    entities = [PdfHistoryEntity::class, TrashEntity::class, CloudDeletionEntity::class],
    version = 7,
    exportSchema = true
)
abstract class AdeelPdfDatabase : RoomDatabase() {
    abstract fun historyDao(): PdfHistoryDao
    abstract fun trashDao(): TrashDao
    abstract fun cloudDeletionDao(): CloudDeletionDao
}
