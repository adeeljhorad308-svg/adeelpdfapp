package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import com.adeelit.pdf.core.pdf.params.ProtectParams
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProtectEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<ProtectParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: ProtectParams,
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
            Timber.e(e, "Error loading document for protection")
            throw AppError.CorruptedFile
        }

        try {
            onProgress(30, "Setting encryption permissions...")
            val ap = AccessPermission().apply {
                setCanPrint(params.allowPrinting)
                setCanExtractContent(params.allowExtraction)
            }

            val spp = StandardProtectionPolicy(params.ownerPassword, params.userPassword, ap).apply {
                encryptionKeyLength = 256
            }

            onProgress(60, "Encrypting document...")
            doc.protect(spp)

            onProgress(90, "Saving protected PDF...")
            params.outputFile.parentFile?.mkdirs()
            doc.save(params.outputFile)
            onProgress(100, "Protection complete")

            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error protecting PDF")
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
