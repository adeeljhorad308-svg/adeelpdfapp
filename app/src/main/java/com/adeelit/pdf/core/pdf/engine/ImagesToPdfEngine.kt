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
    ): File = withContext(Dispatchers.IO) {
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

                val options = BitmapFactory.Options().apply {
                    inSampleSize = 2 // Downsample large photos safely
                }
                val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath, options) ?: continue
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)

                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, params.quality, baos)
                val jpegBytes = baos.toByteArray()

                val pdImage = JPEGFactory.createFromStream(doc, ByteArrayInputStream(jpegBytes))

                val pageWidth = page.mediaBox.width
                val pageHeight = page.mediaBox.height

                val imgWidth = bitmap.width.toFloat()
                val imgHeight = bitmap.height.toFloat()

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

                bitmap.recycle()

                val progress = ((index + 1) * 100) / totalImages
                onProgress(progress, "Converted image ${index + 1} of $totalImages")
            }

            params.outputFile.parentFile?.mkdirs()
            doc.save(params.outputFile)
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
