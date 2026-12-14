package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import com.adeelit.pdf.core.pdf.PageRangeParser
import com.adeelit.pdf.core.pdf.params.RotateParams
import com.adeelit.pdf.core.pdf.params.RotationTargetPages
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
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
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RotateEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<RotateParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: RotateParams,
        onProgress: (percent: Int, message: String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!params.inputFile.exists() || params.inputFile.length() == 0L) {
            throw AppError.CorruptedFile
        }

        val doc: PDDocument = try {
            if (!params.password.isNullOrEmpty()) {
                PDDocument.load(params.inputFile, params.password, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(params.inputFile, MemoryUsageSetting.setupTempFileOnly())
            }
        } catch (e: InvalidPasswordException) {
            if (params.password.isNullOrEmpty()) {
                throw AppError.PasswordRequired
            } else {
                throw AppError.WrongPassword
            }
        } catch (e: Exception) {
            Timber.e(e, "Error loading document for rotation")
            throw AppError.CorruptedFile
        }

        try {
            val totalPages = doc.numberOfPages
            if (totalPages <= 0) {
                throw AppError.CorruptedFile
            }

            val customIndices = if (params.targetPages == RotationTargetPages.CUSTOM) {
                PageRangeParser.parsePageRanges(params.customPages, totalPages)
            } else {
                emptySet()
            }

            for (i in 0 until totalPages) {
                if (!coroutineScope { isActive }) {
                    throw AppError.Cancelled
                }

                val pageNum = i + 1
                val perPage = params.pageRotations
                if (perPage != null) {
                    val extra = ((perPage[i] ?: 0) % 360 + 360) % 360
                    if (extra != 0) {
                        val page = doc.getPage(i)
                        page.rotation = (page.rotation + extra) % 360
                    }
                } else {
                    val shouldRotate = when (params.targetPages) {
                        RotationTargetPages.ALL -> true
                        RotationTargetPages.EVEN -> pageNum % 2 == 0
                        RotationTargetPages.ODD -> pageNum % 2 != 0
                        RotationTargetPages.CUSTOM -> customIndices.contains(i)
                    }

                    if (shouldRotate) {
                        val page = doc.getPage(i)
                        val currentRotation = page.rotation
                        val newRotation = (currentRotation + params.angle.degrees) % 360
                        page.rotation = newRotation
                    }
                }

                val progress = ((i + 1) * 100) / totalPages
                onProgress(progress, "Rotating page ${i + 1} of $totalPages")
            }

            params.outputFile.parentFile?.mkdirs()
            // PDFBox cannot re-save an encrypted document; the user supplied the password, so the output is saved unprotected.
            if (doc.isEncrypted) doc.isAllSecurityToBeRemoved = true
            doc.save(params.outputFile)
            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error processing PDF rotation")
            throw AppError.Unknown(e)
        } finally {
            try {
                doc.close()
            } catch (e: Exception) {
                Timber.w(e, "Error closing PDDocument")
            }
        }
    }
}
