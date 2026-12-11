package com.adeelit.pdf.core.files

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/** MIME type of a Word (.docx) file. */
const val DOCX_MIME_TYPE = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

@Singleton
class OutputSaver @Inject constructor(
    @ApplicationContext private val context: Context
) {

    suspend fun saveToDocuments(inputFile: File, targetFileName: String): Uri = withContext(Dispatchers.IO) {
        val mimeType = when {
            targetFileName.endsWith(".txt", ignoreCase = true) -> "text/plain"
            targetFileName.endsWith(".jpg", ignoreCase = true) || targetFileName.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
            targetFileName.endsWith(".zip", ignoreCase = true) -> "application/zip"
            targetFileName.endsWith(".docx", ignoreCase = true) -> DOCX_MIME_TYPE
            else -> "application/pdf"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, targetFileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/Adeel PDF")
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
                ?: throw IllegalStateException("Failed to create MediaStore entry")

            resolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(inputFile).use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            } ?: throw IllegalStateException("Failed to open output stream for $uri")

            uri
        } else {
            val documentsDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                "Adeel PDF"
            )
            if (!documentsDir.exists()) {
                documentsDir.mkdirs()
            }
            val outputFile = File(documentsDir, targetFileName)
            FileInputStream(inputFile).use { inputStream ->
                FileOutputStream(outputFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            Uri.fromFile(outputFile)
        }
    }

    suspend fun saveToPictures(inputFiles: List<File>, folderName: String = "Adeel PDF"): List<Uri> = withContext(Dispatchers.IO) {
        val savedUris = mutableListOf<Uri>()
        val resolver = context.contentResolver

        for (file in inputFiles) {
            val mimeType = if (file.name.endsWith(".png", ignoreCase = true)) "image/png" else "image/jpeg"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$folderName")
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(file).use { input -> input.copyTo(out) }
                    }
                    savedUris.add(uri)
                }
            } else {
                val picturesDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    folderName
                ).apply { mkdirs() }
                val outputFile = File(picturesDir, file.name)
                FileInputStream(file).use { input ->
                    FileOutputStream(outputFile).use { out -> input.copyTo(out) }
                }
                savedUris.add(Uri.fromFile(outputFile))
            }
        }
        savedUris
    }
}
