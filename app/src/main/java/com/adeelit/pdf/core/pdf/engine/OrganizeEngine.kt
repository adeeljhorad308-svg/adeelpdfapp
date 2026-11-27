package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import com.adeelit.pdf.core.pdf.PdfOptimizer
import com.adeelit.pdf.core.pdf.params.OrganizeParams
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
class OrganizeEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<OrganizeParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: OrganizeParams,
        onProgress: (percent: Int, message: String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!params.inputFile.exists() || params.inputFile.length() == 0L) {
            throw AppError.CorruptedFile
        }

        val srcDoc = try {
            if (!params.password.isNullOrEmpty()) {
                PDDocument.load(params.inputFile, params.password, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(params.inputFile, MemoryUsageSetting.setupTempFileOnly())
            }
        } catch (e: InvalidPasswordException) {
            if (params.password.isNullOrEmpty()) throw AppError.PasswordRequired else throw AppError.WrongPassword
        } catch (e: Exception) {
            Timber.e(e, "Error loading document for organizing")
            throw AppError.CorruptedFile
        }

        val newDoc = PDDocument()
        try {
            val totalPages = params.pageOrder.size
            if (totalPages == 0) throw AppError.CorruptedFile

            for ((index, pageIdx) in params.pageOrder.withIndex()) {
                if (!coroutineScope { isActive }) throw AppError.Cancelled

                if (pageIdx in 0 until srcDoc.numberOfPages) {
                    val page = srcDoc.getPage(pageIdx)
                    val additionalRotation = params.rotations[pageIdx] ?: 0
                    if (additionalRotation != 0) {
                        page.rotation = (page.rotation + additionalRotation) % 360
                    }
                    newDoc.addPage(page)
                }

                val progress = ((index + 1) * 100) / totalPages
                onProgress(progress, "Organizing page ${index + 1} of $totalPages")
            }

            PdfOptimizer.cleanup(newDoc)

            params.outputFile.parentFile?.mkdirs()
            newDoc.save(params.outputFile)
            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error organizing PDF pages")
            throw AppError.Unknown(e)
        } finally {
            try {
                srcDoc.close()
                newDoc.close()
            } catch (e: Exception) {
                Timber.w(e, "Error closing documents")
            }
        }
    }
}
