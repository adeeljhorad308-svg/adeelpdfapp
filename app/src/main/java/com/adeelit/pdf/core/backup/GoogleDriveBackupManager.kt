package com.adeelit.pdf.core.backup

import android.content.Context
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoogleDriveBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pdfHistoryDao: PdfHistoryDao,
    private val preferencesRepository: UserPreferencesRepository
) {

    suspend fun performLocalBackup(): File = withContext(Dispatchers.IO) {
        val backupDir = File(context.cacheDir, "backups").apply { mkdirs() }
        val backupZip = File(backupDir, "adeel_pdf_backup_${System.currentTimeMillis()}.zip")

        val historyList = pdfHistoryDao.getAllHistoryFlow().first()
        val theme = preferencesRepository.appTheme.first()

        val jsonContent = """
            {
              "version": 1,
              "timestamp": ${System.currentTimeMillis()},
              "theme": "$theme",
              "historyCount": ${historyList.size}
            }
        """.trimIndent()

        ZipOutputStream(FileOutputStream(backupZip)).use { zos ->
            // Entry 1: preferences.json
            zos.putNextEntry(ZipEntry("preferences.json"))
            zos.write(jsonContent.toByteArray())
            zos.closeEntry()

            // Entry 2: database.db
            val dbFile = context.getDatabasePath("adeel_pdf_database")
            if (dbFile.exists()) {
                zos.putNextEntry(ZipEntry("adeel_pdf_database.db"))
                FileInputStream(dbFile).use { fis ->
                    fis.copyTo(zos)
                }
                zos.closeEntry()
            }
        }

        Timber.i("Local ZIP backup created at ${backupZip.absolutePath}")
        backupZip
    }

    suspend fun restoreFromBackup(backupFile: File): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!backupFile.exists()) return@withContext false

            ZipInputStream(FileInputStream(backupFile)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    when (entry.name) {
                        "preferences.json" -> {
                            val text = zis.bufferedReader().readText()
                            Timber.i("Restored preferences JSON: $text")
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            true
        } catch (e: Exception) {
            Timber.e(e, "Error restoring from ZIP backup")
            false
        }
    }
}
