package com.adeelit.pdf.core.backup

import android.content.Context
import android.net.Uri
import com.adeelit.pdf.data.local.AdeelPdfDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalBackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AdeelPdfDatabase
) {

    suspend fun exportBackup(destUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            try {
                database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL);").close()
            } catch (e: Exception) {
                Timber.w(e, "WAL Checkpoint failed")
            }

            val dbFile = context.getDatabasePath("adeel_pdf_database")
            val walFile = context.getDatabasePath("adeel_pdf_database-wal")
            val shmFile = context.getDatabasePath("adeel_pdf_database-shm")

            val jsonContent = """
                {
                  "version": 1,
                  "appVersion": "1.1.0",
                  "timestamp": ${System.currentTimeMillis()}
                }
            """.trimIndent()

            context.contentResolver.openOutputStream(destUri)?.use { outputStream ->
                ZipOutputStream(outputStream).use { zos ->
                    zos.putNextEntry(ZipEntry("version.json"))
                    zos.write(jsonContent.toByteArray())
                    zos.closeEntry()

                    if (dbFile.exists()) {
                        zos.putNextEntry(ZipEntry("adeel_pdf_database.db"))
                        FileInputStream(dbFile).use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                    if (walFile.exists()) {
                        zos.putNextEntry(ZipEntry("adeel_pdf_database.db-wal"))
                        FileInputStream(walFile).use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                    if (shmFile.exists()) {
                        zos.putNextEntry(ZipEntry("adeel_pdf_database.db-shm"))
                        FileInputStream(shmFile).use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            } ?: throw IllegalStateException("Could not open output stream for export")
        }
    }

    suspend fun validateAndRestoreBackup(srcUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val tempDir = File(context.cacheDir, "temp_restore_${System.currentTimeMillis()}").apply { mkdirs() }
            try {
                context.contentResolver.openInputStream(srcUri)?.use { inputStream ->
                    validateAndExtractZip(inputStream, tempDir)
                } ?: throw IllegalStateException("Could not open input stream for restore")

                val restoredDb = File(tempDir, "adeel_pdf_database.db")
                if (!restoredDb.exists()) {
                    throw IllegalArgumentException("Invalid backup file: Missing database entry")
                }

                database.close()

                val targetDb = context.getDatabasePath("adeel_pdf_database")
                val targetWal = context.getDatabasePath("adeel_pdf_database-wal")
                val targetShm = context.getDatabasePath("adeel_pdf_database-shm")

                if (targetWal.exists()) targetWal.delete()
                if (targetShm.exists()) targetShm.delete()

                restoredDb.copyTo(targetDb, overwrite = true)

                val restoredWal = File(tempDir, "adeel_pdf_database.db-wal")
                if (restoredWal.exists()) restoredWal.copyTo(targetWal, overwrite = true)

                val restoredShm = File(tempDir, "adeel_pdf_database.db-shm")
                if (restoredShm.exists()) restoredShm.copyTo(targetShm, overwrite = true)

            } finally {
                tempDir.deleteRecursively()
            }
        }
    }

    companion object {
        @Throws(SecurityException::class, IllegalArgumentException::class)
        fun validateAndExtractZip(inputStream: InputStream, destinationDir: File) {
            val canonicalDestinationDir = destinationDir.canonicalPath
            ZipInputStream(inputStream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (name.contains("..") || name.startsWith("/") || name.startsWith("\\")) {
                        throw SecurityException("Path traversal attempt detected in ZIP entry: $name")
                    }
                    val targetFile = File(destinationDir, name)
                    if (!targetFile.canonicalPath.startsWith(canonicalDestinationDir)) {
                        throw SecurityException("Target file $name is outside destination directory")
                    }
                    if (entry.isDirectory) {
                        targetFile.mkdirs()
                    } else {
                        targetFile.parentFile?.mkdirs()
                        FileOutputStream(targetFile).use { fos ->
                            zis.copyTo(fos)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
    }
}
