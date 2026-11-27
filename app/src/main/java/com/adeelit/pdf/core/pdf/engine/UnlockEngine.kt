package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import com.adeelit.pdf.core.pdf.params.UnlockParams
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UnlockEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<UnlockParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: UnlockParams,
        onProgress: (percent: Int, message: String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!params.inputFile.exists() || params.inputFile.length() == 0L) {
            throw AppError.CorruptedFile
        }

        val doc = try {
            PDDocument.load(params.inputFile, params.password, MemoryUsageSetting.setupTempFileOnly())
        } catch (e: InvalidPasswordException) {
            throw AppError.WrongPassword
        } catch (e: Exception) {
            Timber.e(e, "Error loading document for unlocking")
            throw AppError.CorruptedFile
        }

        try {
            onProgress(50, "Removing password protection...")
            doc.isAllSecurityToBeRemoved = true

            onProgress(90, "Saving unlocked PDF...")
            params.outputFile.parentFile?.mkdirs()
            doc.save(params.outputFile)
            onProgress(100, "Unlock complete")

            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error unlocking PDF")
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
