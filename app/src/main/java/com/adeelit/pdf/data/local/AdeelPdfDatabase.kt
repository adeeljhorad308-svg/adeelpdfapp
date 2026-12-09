package com.adeelit.pdf.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.local.dao.TrashDao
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

@Database(
    entities = [PdfHistoryEntity::class, TrashEntity::class],
    version = 6,
    exportSchema = true
)
abstract class AdeelPdfDatabase : RoomDatabase() {
    abstract fun historyDao(): PdfHistoryDao
    abstract fun trashDao(): TrashDao
}
