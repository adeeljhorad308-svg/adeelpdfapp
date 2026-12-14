package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import com.adeelit.pdf.core.pdf.params.WatermarkParams
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.util.Matrix
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WatermarkEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<WatermarkParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: WatermarkParams,
        onProgress: (percent: Int, message: String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!params.inputFile.exists() || params.inputFile.length() == 0L) {
            throw AppError.CorruptedFile
        }

        val doc = try {
            if (!params.password.isNullOrEmpty()) {
                PDDocument.load(params.inputFile, params.password, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(params.inputFile, MemoryUsageSetting.setupTempFileOnly())
            }
        } catch (_: InvalidPasswordException) {
            throw if (params.password.isNullOrEmpty()) AppError.PasswordRequired else AppError.WrongPassword
        } catch (_: Exception) {
            throw AppError.CorruptedFile
        }

        try {
            val totalPages = doc.numberOfPages
            if (totalPages <= 0) throw AppError.CorruptedFile

            val font = PDType1Font.HELVETICA_BOLD
            val fontSize = params.fontSize
            val watermarkText = params.text.ifBlank { "WATERMARK" }

            val extendedGraphicsState = PDExtendedGraphicsState().apply {
                nonStrokingAlphaConstant = params.opacity.coerceIn(0.05f, 1.0f)
            }

            for (i in 0 until totalPages) {
                if (!coroutineScope { isActive }) {
                    doc.close()
                    throw AppError.Cancelled
                }

                val page = doc.getPage(i)
                val pageWidth = page.mediaBox.width
                val pageHeight = page.mediaBox.height

                val textWidth = (font.getStringWidth(watermarkText) / 1000f) * fontSize
                val textHeight = fontSize

                val centerX = pageWidth / 2f
                val centerY = pageHeight / 2f

                val rad = Math.toRadians(params.rotationAngleDegrees.toDouble())
                val cos = Math.cos(rad).toFloat()
                val sin = Math.sin(rad).toFloat()

                val matrix = Matrix(cos, sin, -sin, cos, centerX - (textWidth / 2f * cos), centerY - (textHeight / 2f * sin))

                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    cs.setGraphicsStateParameters(extendedGraphicsState)
                    cs.beginText()
                    cs.setFont(font, fontSize)
                    cs.setNonStrokingColor(0.5f, 0.5f, 0.5f)
                    cs.setTextMatrix(matrix)
                    cs.showText(watermarkText)
                    cs.endText()
                }

                val progress = ((i + 1) * 100) / totalPages
                onProgress(progress, "Applied watermark to page ${i + 1} of $totalPages")
            }

            params.outputFile.parentFile?.mkdirs()
            // PDFBox cannot re-save an encrypted document; the user supplied the password, so the output is saved unprotected.
            if (doc.isEncrypted) doc.isAllSecurityToBeRemoved = true
            doc.save(params.outputFile)
            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error adding watermark")
            throw AppError.Unknown(e)
        } finally {
            try {
                doc.close()
            } catch (_: Exception) {}
        }
    }
}
