package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import com.adeelit.pdf.core.pdf.params.PageNumberFormat
import com.adeelit.pdf.core.pdf.params.PageNumberPosition
import com.adeelit.pdf.core.pdf.params.PageNumbersParams
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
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
class PageNumbersEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<PageNumbersParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: PageNumbersParams,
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

            val font = PDType1Font.HELVETICA
            val fontSize = 10f
            val margin = 36f

            for (i in 0 until totalPages) {
                if (!coroutineScope { isActive }) {
                    doc.close()
                    throw AppError.Cancelled
                }

                val page = doc.getPage(i)
                val pageNum = i + params.startNumber

                val text = when (params.format) {
                    PageNumberFormat.NUMBER_ONLY -> "$pageNum"
                    PageNumberFormat.PAGE_N -> "Page $pageNum"
                    PageNumberFormat.PAGE_N_OF_M -> "Page $pageNum of ${totalPages + params.startNumber - 1}"
                    PageNumberFormat.NUM_OF_M -> "$pageNum / ${totalPages + params.startNumber - 1}"
                }

                val textWidth = (font.getStringWidth(text) / 1000f) * fontSize
                val pageWidth = page.mediaBox.width
                val pageHeight = page.mediaBox.height

                val x = when (params.position) {
                    PageNumberPosition.TOP_LEFT, PageNumberPosition.BOTTOM_LEFT -> margin
                    PageNumberPosition.TOP_CENTER, PageNumberPosition.BOTTOM_CENTER -> (pageWidth - textWidth) / 2f
                    PageNumberPosition.TOP_RIGHT, PageNumberPosition.BOTTOM_RIGHT -> pageWidth - margin - textWidth
                }

                val y = when (params.position) {
                    PageNumberPosition.TOP_LEFT, PageNumberPosition.TOP_CENTER, PageNumberPosition.TOP_RIGHT -> pageHeight - margin
                    PageNumberPosition.BOTTOM_LEFT, PageNumberPosition.BOTTOM_CENTER, PageNumberPosition.BOTTOM_RIGHT -> margin
                }

                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    cs.beginText()
                    cs.setFont(font, fontSize)
                    cs.setNonStrokingColor(0.2f, 0.2f, 0.2f)
                    cs.newLineAtOffset(x, y)
                    cs.showText(text)
                    cs.endText()
                }

                val progress = ((i + 1) * 100) / totalPages
                onProgress(progress, "Numbered page ${i + 1} of $totalPages")
            }

            params.outputFile.parentFile?.mkdirs()
            // PDFBox cannot re-save an encrypted document; the user supplied the password, so the output is saved unprotected.
            if (doc.isEncrypted) doc.isAllSecurityToBeRemoved = true
            doc.save(params.outputFile)
            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error adding page numbers")
            throw AppError.Unknown(e)
        } finally {
            try {
                doc.close()
            } catch (_: Exception) {}
        }
    }
}
