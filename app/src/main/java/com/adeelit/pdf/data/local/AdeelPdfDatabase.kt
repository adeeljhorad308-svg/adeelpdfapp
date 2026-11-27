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

@Database(
    entities = [PdfHistoryEntity::class, TrashEntity::class],
    version = 4,
    exportSchema = true
)
abstract class AdeelPdfDatabase : RoomDatabase() {
    abstract fun historyDao(): PdfHistoryDao
    abstract fun trashDao(): TrashDao
}
