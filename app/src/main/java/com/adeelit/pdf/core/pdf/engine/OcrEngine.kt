package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import com.adeelit.pdf.core.pdf.params.OcrParams
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OcrEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<OcrParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: OcrParams,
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
            Timber.e(e, "Error loading document for OCR text extraction")
            throw AppError.CorruptedFile
        }

        try {
            onProgress(20, "Extracting text from document...")
            val stripper = PDFTextStripper()
            val extractedText = stripper.getText(doc)

            onProgress(80, "Writing extracted text...")
            params.outputFile.parentFile?.mkdirs()
            params.outputFile.writeText(extractedText, Charsets.UTF_8)

            onProgress(100, "Text extraction complete")
            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error extracting text from PDF")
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
