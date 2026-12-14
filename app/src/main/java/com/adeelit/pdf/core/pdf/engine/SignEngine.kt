package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import com.adeelit.pdf.core.pdf.params.SignParams
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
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

    fun cropSignature(bitmap: Bitmap, paddingPx: Int = 8): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        var minX = width
        var minY = height
        var maxX = 0
        var maxY = 0

        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = bitmap.getPixel(x, y)
                val alpha = (pixel shr 24) and 0xff
                if (alpha > 10) {
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                }
            }
        }

        if (minX > maxX || minY > maxY) return bitmap

        minX = (minX - paddingPx).coerceAtLeast(0)
        minY = (minY - paddingPx).coerceAtLeast(0)
        maxX = (maxX + paddingPx).coerceAtMost(width - 1)
        maxY = (maxY + paddingPx).coerceAtMost(height - 1)

        val cropWidth = (maxX - minX + 1).coerceAtLeast(1)
        val cropHeight = (maxY - minY + 1).coerceAtLeast(1)

        return Bitmap.createBitmap(bitmap, minX, minY, cropWidth, cropHeight)
    }

    override suspend fun process(
        params: SignParams,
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

            onProgress(20, "Preparing signature...")
            val croppedSig = cropSignature(params.signatureBitmap)
            val pdImage = LosslessFactory.createFromImage(doc, croppedSig)

            val pagesToSign = when (params.repeatMode) {
                "ALL" -> (0 until totalPages).toList()
                "LAST" -> listOf(totalPages - 1)
                else -> listOf(params.targetPageIndex.coerceIn(0, totalPages - 1))
            }

            pagesToSign.forEachIndexed { idx, pageIndex ->
                val page = doc.getPage(pageIndex)
                val pageWidth = page.mediaBox.width
                val pageHeight = page.mediaBox.height

                val drawWidth = pageWidth * params.normWidth.coerceIn(0.05f, 0.9f)
                // normHeight <= 0 means "keep the signature's own shape" so it is never stretched.
                val drawHeight = if (params.normHeight <= 0f) {
                    (drawWidth * croppedSig.height / croppedSig.width.coerceAtLeast(1)).coerceAtMost(pageHeight * 0.9f)
                } else {
                    pageHeight * params.normHeight.coerceIn(0.05f, 0.9f)
                }

                val x = (pageWidth * params.normX.coerceIn(0f, 1f)) - (drawWidth / 2f)
                val y = (pageHeight * (1f - params.normY.coerceIn(0f, 1f))) - (drawHeight / 2f)

                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    cs.drawImage(
                        pdImage,
                        x.coerceIn(0f, (pageWidth - drawWidth).coerceAtLeast(0f)),
                        y.coerceIn(0f, (pageHeight - drawHeight).coerceAtLeast(0f)),
                        drawWidth,
                        drawHeight
                    )
                }

                val progress = 30 + ((idx + 1) * 60) / pagesToSign.size
                onProgress(progress, "Embedding signature on page ${pageIndex + 1}...")
            }

            onProgress(95, "Saving signed PDF...")
            params.outputFile.parentFile?.mkdirs()
            // PDFBox cannot re-save an encrypted document; the user supplied the password, so the output is saved unprotected.
            if (doc.isEncrypted) doc.isAllSecurityToBeRemoved = true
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
