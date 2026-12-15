package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.adeelit.pdf.core.pdf.params.ImagesToPdfParams
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImagesToPdfEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<ImagesToPdfParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: ImagesToPdfParams,
        onProgress: (percent: Int, message: String) -> Unit
    ): File = withContext(Dispatchers.Default) {
        if (params.imageFiles.isEmpty()) {
            throw AppError.CorruptedFile
        }

        val doc = PDDocument()
        val totalImages = params.imageFiles.size

        try {
            for ((index, imageFile) in params.imageFiles.withIndex()) {
                if (!coroutineScope { isActive }) {
                    doc.close()
                    throw AppError.Cancelled
                }

                // Check dimensions first
                val boundsOptions = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeFile(imageFile.absolutePath, boundsOptions)
                val origWidth = boundsOptions.outWidth
                val origHeight = boundsOptions.outHeight

                if (origWidth <= 0 || origHeight <= 0) continue

                // Decode no larger than needed (a 12 MP photo does not need all its pixels on an A4 page).
                var sample = 1
                while (maxOf(origWidth, origHeight) / (sample * 2) >= MAX_EDGE) sample *= 2
                val rawBitmap = BitmapFactory.decodeFile(imageFile.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: continue

                val longEdge = maxOf(rawBitmap.width, rawBitmap.height)
                var finalBitmap = if (longEdge > MAX_EDGE) {
                    val scale = MAX_EDGE.toFloat() / longEdge
                    val scaled = Bitmap.createScaledBitmap(rawBitmap, (rawBitmap.width * scale).toInt(), (rawBitmap.height * scale).toInt(), true)
                    if (scaled != rawBitmap) rawBitmap.recycle()
                    scaled
                } else {
                    rawBitmap
                }

                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)

                // Keep each page inside the size budget: lower the quality, then the resolution, until it fits.
                var quality = params.quality
                var jpegBytes = jpeg(finalBitmap, quality)
                while (jpegBytes.size > PAGE_TARGET_BYTES && quality > MIN_QUALITY) {
                    quality -= 8
                    jpegBytes = jpeg(finalBitmap, quality)
                }
                var shrinks = 0
                while (jpegBytes.size > PAGE_TARGET_BYTES * 1.2 && shrinks < 3) {
                    val smaller = Bitmap.createScaledBitmap(finalBitmap, (finalBitmap.width * 0.85f).toInt().coerceAtLeast(200), (finalBitmap.height * 0.85f).toInt().coerceAtLeast(200), true)
                    if (smaller != finalBitmap) finalBitmap.recycle()
                    finalBitmap = smaller
                    jpegBytes = jpeg(finalBitmap, quality)
                    shrinks++
                }
                val pdImage = JPEGFactory.createFromStream(doc, ByteArrayInputStream(jpegBytes))

                val pageWidth = page.mediaBox.width
                val pageHeight = page.mediaBox.height

                val imgWidth = finalBitmap.width.toFloat()
                val imgHeight = finalBitmap.height.toFloat()

                var drawWidth = pageWidth
                var drawHeight = imgHeight * (pageWidth / imgWidth)

                if (drawHeight > pageHeight) {
                    drawHeight = pageHeight
                    drawWidth = imgWidth * (pageHeight / imgHeight)
                }

                val x = (pageWidth - drawWidth) / 2f
                val y = (pageHeight - drawHeight) / 2f

                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.OVERWRITE, true, true).use { contentStream ->
                    contentStream.drawImage(pdImage, x, y, drawWidth, drawHeight)
                }

                finalBitmap.recycle()

                val progress = ((index + 1) * 100) / totalImages
                onProgress(progress, "Converted image ${index + 1} of $totalImages")
            }

            withContext(Dispatchers.IO) {
                params.outputFile.parentFile?.mkdirs()
                doc.save(params.outputFile)
            }
            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error converting images to PDF")
            throw AppError.Unknown(e)
        } finally {
            try {
                doc.close()
            } catch (e: Exception) {
                Timber.w(e, "Error closing document")
            }
        }
    }

    private fun jpeg(bitmap: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(MIN_QUALITY, 95), out)
        return out.toByteArray()
    }

    private companion object {
        /** About 150 dpi on A4: sharp text, small file. */
        const val MAX_EDGE = 1754
        /** Balanced quality budget (AGENTS.md: at most about 400 KB per page for normal phone photos). */
        const val PAGE_TARGET_BYTES = 360_000
        const val MIN_QUALITY = 50
    }
}