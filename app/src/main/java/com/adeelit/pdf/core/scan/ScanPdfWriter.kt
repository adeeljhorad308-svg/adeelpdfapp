package com.adeelit.pdf.core.scan

import android.content.Context
import android.graphics.BitmapFactory
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builds the scan PDF straight from the already-sized JPEG files. The pictures are embedded
 * as they are (no second compression), so the PDF is about as big as the sum of its pictures
 * and quality is not lost twice. Works through a temp file, so 200 pages do not fill memory.
 */
@Singleton
class ScanPdfWriter @Inject constructor(
    @ApplicationContext private val context: Context
) {
    init {
        PDFBoxResourceLoader.init(context)
    }

    suspend fun write(
        jpegFiles: List<File>,
        output: File,
        onProgress: (percent: Int) -> Unit
    ): File = withContext(Dispatchers.Default) {
        if (jpegFiles.isEmpty()) throw AppError.CorruptedFile
        val doc = PDDocument(MemoryUsageSetting.setupTempFileOnly())
        try {
            jpegFiles.forEachIndexed { index, file ->
                currentCoroutineContext().ensureActive()
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@forEachIndexed

                val landscape = bounds.outWidth > bounds.outHeight
                val pageSize = if (landscape) PDRectangle(PDRectangle.A4.height, PDRectangle.A4.width) else PDRectangle.A4
                val page = PDPage(pageSize)
                doc.addPage(page)

                val image = FileInputStream(file).use { JPEGFactory.createFromStream(doc, it) }
                val pw = pageSize.width
                val ph = pageSize.height
                var dw = pw
                var dh = bounds.outHeight * (pw / bounds.outWidth)
                if (dh > ph) {
                    dh = ph
                    dw = bounds.outWidth * (ph / bounds.outHeight)
                }
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.OVERWRITE, true, true).use {
                    it.drawImage(image, (pw - dw) / 2f, (ph - dh) / 2f, dw, dh)
                }
                onProgress(((index + 1) * 100) / jpegFiles.size)
            }
            output.parentFile?.mkdirs()
            doc.save(output)
            output
        } catch (e: AppError) {
            throw e
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Could not write scan PDF")
            throw AppError.Unknown(e)
        } finally {
            runCatching { doc.close() }
        }
    }
}
