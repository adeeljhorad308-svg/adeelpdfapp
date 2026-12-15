package com.adeelit.pdf.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.PdfDocumentInfo
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FileRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val pdfRendererMutex = Mutex()

    suspend fun inspectPdf(uri: Uri, password: String? = null): PdfDocumentInfo = withContext(Dispatchers.IO) {
        val (fileName, fileSize) = getFileNameAndSize(uri)

        if (fileSize <= 0) {
            throw AppError.CorruptedFile
        }

        validatePdfHeader(uri)

        val workDir = File(context.cacheDir, "work/temp_${System.currentTimeMillis()}")
        workDir.mkdirs()
        val tempFile = File(workDir, "inspect.pdf")

        try {
            copyUriToFile(uri, tempFile)

            var pageCount = 0
            var isEncrypted = false
            // Android's PdfRenderer cannot open a protected file, so after the password has been checked the page
            // images come from an unprotected copy that lives only in the private cache.
            var renderFile = tempFile

            try {
                if (password != null) {
                    PDDocument.load(tempFile, password, com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                        pageCount = doc.numberOfPages
                        isEncrypted = doc.isEncrypted
                        if (isEncrypted) {
                            val plain = File(workDir, "view.pdf")
                            doc.isAllSecurityToBeRemoved = true
                            doc.save(plain)
                            renderFile = plain
                        }
                    }
                } else {
                    PDDocument.load(tempFile).use { doc ->
                        pageCount = doc.numberOfPages
                        isEncrypted = doc.isEncrypted
                    }
                }
            } catch (e: InvalidPasswordException) {
                if (password == null) {
                    throw AppError.PasswordRequired
                } else {
                    throw AppError.WrongPassword
                }
            } catch (e: Exception) {
                Timber.e(e, "Error inspecting PDF with PDFBox")
                throw AppError.CorruptedFile
            }

            var thumbnail: Bitmap? = null
            if (!isEncrypted || password != null) {
                thumbnail = renderFirstPageThumbnail(renderFile)
            }

            PdfDocumentInfo(
                uri = uri,
                fileName = fileName,
                fileSize = fileSize,
                pageCount = pageCount,
                isEncrypted = isEncrypted,
                localCachePath = renderFile.absolutePath,
                thumbnailBitmap = thumbnail
            )
        } finally {
            // Keep or clean temp inspection folder if needed
        }
    }

    suspend fun copyToCache(uri: Uri, jobId: String, index: Int = 0): File = withContext(Dispatchers.IO) {
        val jobDir = File(context.cacheDir, "work/$jobId")
        if (!jobDir.exists()) {
            jobDir.mkdirs()
        }
        val destinationFile = File(jobDir, "input_$index.pdf")
        copyUriToFile(uri, destinationFile)
        destinationFile
    }

    fun checkFreeStorage(requiredBytes: Long) {
        val freeSpace = context.cacheDir.freeSpace
        if (freeSpace < requiredBytes * 2) {
            throw AppError.NotEnoughStorage
        }
    }

    private fun getFileNameAndSize(uri: Uri): Pair<String, Long> {
        var name = "document.pdf"
        var size = 0L

        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)

                if (nameIndex != -1) {
                    name = cursor.getString(nameIndex) ?: "document.pdf"
                }
                if (sizeIndex != -1) {
                    size = cursor.getLong(sizeIndex)
                }
            }
        }
        return Pair(name, size)
    }

    private fun validatePdfHeader(uri: Uri) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArray(1024)
            val bytesRead = stream.read(buffer)
            if (bytesRead < 5) throw AppError.CorruptedFile
            val header = String(buffer, 0, bytesRead, Charsets.US_ASCII)
            if (!header.contains("%PDF-")) {
                throw AppError.UnsupportedFile
            }
        } ?: throw AppError.CorruptedFile
    }

    private fun copyUriToFile(uri: Uri, destination: File) {
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            FileOutputStream(destination).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
        } ?: throw AppError.CorruptedFile
    }

    private suspend fun renderFirstPageThumbnail(file: File): Bitmap? = pdfRendererMutex.withLock {
        try {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            if (renderer.pageCount > 0) {
                val page = renderer.openPage(0)
                val width = 200
                val height = (200f * (page.height.toFloat() / page.width.toFloat())).toInt()
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()
                renderer.close()
                pfd.close()
                bitmap
            } else {
                renderer.close()
                pfd.close()
                null
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to render thumbnail")
            null
        }
    }

    suspend fun getDocumentInfo(uri: Uri): PdfDocumentInfo = withContext(Dispatchers.IO) {
        val (fileName, fileSize) = getFileNameAndSize(uri)
        PdfDocumentInfo(
            uri = uri,
            fileName = fileName,
            fileSize = fileSize,
            pageCount = 0,
            isEncrypted = true
        )
    }
}
