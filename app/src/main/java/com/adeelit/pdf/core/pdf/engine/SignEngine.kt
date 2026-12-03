package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import com.adeelit.pdf.core.pdf.params.SignParams
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SignEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<SignParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: SignParams,
        onProgress: (percent: Int, message: String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!params.inputFile.exists() || params.inputFile.length() == 0L) {
            throw AppError.CorruptedFile
        }

        val doc = try {
            PDDocument.load(params.inputFile)
        } catch (_: Exception) {
            throw AppError.CorruptedFile
        }

        try {
            val totalPages = doc.numberOfPages
            if (totalPages <= 0) throw AppError.CorruptedFile

            val pageIndex = params.targetPageIndex.coerceIn(0, totalPages - 1)
            val page = doc.getPage(pageIndex)

            onProgress(30, "Preparing signature...")

            val pdImage = LosslessFactory.createFromImage(doc, params.signatureBitmap)

            val pageWidth = page.mediaBox.width
            val pageHeight = page.mediaBox.height

            val drawWidth = pageWidth * params.normWidth.coerceIn(0.05f, 0.9f)
            val drawHeight = pageHeight * params.normHeight.coerceIn(0.05f, 0.9f)

            val x = (pageWidth * params.normX.coerceIn(0f, 1f)) - (drawWidth / 2f)
            val y = (pageHeight * (1f - params.normY.coerceIn(0f, 1f))) - (drawHeight / 2f)

            onProgress(60, "Embedding signature on page ${pageIndex + 1}...")

            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                cs.drawImage(pdImage, x.coerceIn(0f, pageWidth - drawWidth), y.coerceIn(0f, pageHeight - drawHeight), drawWidth, drawHeight)
            }

            onProgress(90, "Saving signed PDF...")

            params.outputFile.parentFile?.mkdirs()
            doc.save(params.outputFile)
            onProgress(100, "Signed PDF created!")
            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error signing PDF")
            throw AppError.Unknown(e)
        } finally {
            try {
                doc.close()
            } catch (_: Exception) {}
        }
    }
}
