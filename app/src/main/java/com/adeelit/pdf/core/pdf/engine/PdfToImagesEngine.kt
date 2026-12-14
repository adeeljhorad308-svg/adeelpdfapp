package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.adeelit.pdf.core.files.FileNameGenerator
import com.adeelit.pdf.core.pdf.params.PdfToImagesParams
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.ToolType
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PdfToImagesEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<PdfToImagesParams> {

    override suspend fun process(
        params: PdfToImagesParams,
        onProgress: (percent: Int, message: String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!params.inputFile.exists() || params.inputFile.length() == 0L) {
            throw AppError.CorruptedFile
        }

        params.outputDir.mkdirs()

        // PdfRenderer cannot open password-protected files, so render from a temporary
        // unprotected copy (deleted right after, never leaves the cache folder).
        val decrypted = if (!params.password.isNullOrEmpty()) decryptedCopy(params) else null
        try {
            renderPages(params, decrypted ?: params.inputFile, onProgress)
        } finally {
            decrypted?.delete()
        }
    }

    private fun decryptedCopy(params: PdfToImagesParams): File {
        val copy = File(params.outputDir.parentFile ?: context.cacheDir, "decrypted_${params.jobId}.pdf")
        try {
            PDDocument.load(params.inputFile, params.password, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                doc.isAllSecurityToBeRemoved = true
                doc.save(copy)
            }
        } catch (_: InvalidPasswordException) {
            copy.delete()
            throw AppError.WrongPassword
        } catch (e: Exception) {
            copy.delete()
            Timber.e(e, "Could not open protected PDF for export")
            throw AppError.CorruptedFile
        }
        return copy
    }

    private suspend fun renderPages(
        params: PdfToImagesParams,
        source: File,
        onProgress: (percent: Int, message: String) -> Unit
    ): File {
        val pfd = try {
            ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY)
        } catch (e: Exception) {
            throw AppError.CorruptedFile
        }

        return try {
            val renderer = PdfRenderer(pfd)
            val pageCount = renderer.pageCount
            if (pageCount <= 0) throw AppError.CorruptedFile

            val originalName = params.originalFileName.ifBlank { params.inputFile.name }
            val generatedFiles = mutableListOf<File>()

            val pagesToExport = (0 until pageCount).filter { params.selectedPages == null || it in params.selectedPages }
            if (pagesToExport.isEmpty()) throw AppError.CorruptedFile

            for ((position, i) in pagesToExport.withIndex()) {
                if (!coroutineScope { isActive }) throw AppError.Cancelled

                val page = renderer.openPage(i)
                val width = (page.width * 2).coerceAtLeast(800)
                val height = (page.height * 2).coerceAtLeast(1000)

                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()

                val fileName = FileNameGenerator.generateName(originalName, ToolType.PDF_TO_IMAGES, pageNumber = i + 1)
                val imageFile = File(params.outputDir, fileName)

                FileOutputStream(imageFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, params.quality, out)
                }
                bitmap.recycle()
                generatedFiles.add(imageFile)

                val progress = ((position + 1) * 100) / pagesToExport.size
                onProgress(progress, "Exported page ${position + 1} of ${pagesToExport.size}")
            }

            renderer.close()
            pfd.close()

            params.outputDir
        } catch (e: AppError) {
            pfd.close()
            throw e
        } catch (e: Exception) {
            pfd.close()
            Timber.e(e, "Error converting PDF to images")
            throw AppError.Unknown(e)
        }
    }
}
