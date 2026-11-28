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

                // Decode bitmap at full quality (no inSampleSize = 2)
                val rawBitmap = BitmapFactory.decodeFile(imageFile.absolutePath) ?: continue

                // Cap long edge at 2480 px if larger
                val maxEdge = maxOf(origWidth, origHeight)
                val finalBitmap = if (maxEdge > 2480) {
                    val scale = 2480f / maxEdge
                    val targetW = (origWidth * scale).toInt()
                    val targetH = (origHeight * scale).toInt()
                    val scaled = Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true)
                    if (scaled != rawBitmap) {
                        rawBitmap.recycle()
                    }
                    scaled
                } else {
                    rawBitmap
                }

                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)

                val baos = ByteArrayOutputStream()
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, params.quality, baos)
                val jpegBytes = baos.toByteArray()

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
}
