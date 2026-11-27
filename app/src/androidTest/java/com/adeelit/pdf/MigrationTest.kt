package com.adeelit.pdf

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.support.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.adeelit.pdf.data.local.AdeelPdfDatabase
import com.adeelit.pdf.data.local.MIGRATION_4_5
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import org.junit.Assert.assertEquals

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val TEST_DB = "migration-test"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AdeelPdfDatabase::class.java.canonicalName
    )

    @Test
    @Throws(IOException::class)
    fun migrate4To5() {
        var db: SupportSQLiteDatabase = helper.createDatabase(TEST_DB, 4).apply {
            execSQL("INSERT INTO pdf_history (id, fileName, filePath, fileUri, toolTypeCode, pageCount, fileSize, timestamp, syncStatus, cloudUrl, remoteId, lastSyncedAt, userId, syncState, remoteUpdatedAt, deviceId) VALUES (1, 'test.pdf', '/path/test.pdf', 'file:///test.pdf', 'MERGE', 5, 1024, 123456789, 'LOCAL_ONLY', NULL, NULL, 0, 'GUEST', 'LOCAL', 0, '')")
            close()
        }

        db = helper.runMigrationsAndValidate(TEST_DB, 5, true, MIGRATION_4_5)

        val cursor = db.query("SELECT * FROM pdf_history")
        assertEquals(true, cursor.moveToFirst())
        assertEquals("test.pdf", cursor.getString(cursor.getColumnIndexOrThrow("fileName")))
        cursor.close()
    }
}
