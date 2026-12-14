package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import com.adeelit.pdf.core.pdf.PdfOptimizer
import com.adeelit.pdf.core.pdf.params.CompressParams
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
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
class CompressEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<CompressParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: CompressParams,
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
        } catch (e: InvalidPasswordException) {
            if (params.password.isNullOrEmpty()) throw AppError.PasswordRequired else throw AppError.WrongPassword
        } catch (e: Exception) {
            Timber.e(e, "Error loading document for compression")
            throw AppError.CorruptedFile
        }

        try {
            val totalPages = doc.numberOfPages
            if (totalPages <= 0) throw AppError.CorruptedFile

            val qualityPercent = (params.level.quality * 100).toInt()

            for (i in 0 until totalPages) {
                if (!coroutineScope { isActive }) throw AppError.Cancelled

                val page = doc.getPage(i)
                val resources = page.resources
                if (resources != null) {
                    for (xObjectName in resources.xObjectNames) {
                        if (resources.isImageXObject(xObjectName)) {
                            try {
                                val xObject = resources.getXObject(xObjectName)
                                if (xObject is PDImageXObject) {
                                    val image = xObject.image
                                    if (image != null) {
                                        val baos = ByteArrayOutputStream()
                                        image.compress(Bitmap.CompressFormat.JPEG, qualityPercent, baos)
                                        val compressedBytes = baos.toByteArray()

                                        val compressedImage = JPEGFactory.createFromStream(doc, ByteArrayInputStream(compressedBytes))
                                        resources.put(xObjectName, compressedImage)
                                        image.recycle()
                                    }
                                }
                            } catch (e: Exception) {
                                Timber.w(e, "Could not compress image XObject $xObjectName on page $i")
                            }
                        }
                    }
                }

                val progress = ((i + 1) * 100) / totalPages
                onProgress(progress, "Compressing page ${i + 1} of $totalPages")
            }

            PdfOptimizer.cleanup(doc)

            params.outputFile.parentFile?.mkdirs()
            // PDFBox cannot re-save an encrypted document; the user supplied the password, so the output is saved unprotected.
            if (doc.isEncrypted) doc.isAllSecurityToBeRemoved = true
            doc.save(params.outputFile)
            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error during PDF compression")
            throw AppError.Unknown(e)
        } finally {
            try {
                doc.close()
            } catch (e: Exception) {
                Timber.w(e, "Error closing document after compression")
            }
        }
    }
}
