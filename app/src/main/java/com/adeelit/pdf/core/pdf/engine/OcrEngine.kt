package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.adeelit.pdf.core.pdf.params.OcrParams
import com.adeelit.pdf.domain.model.AppError
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.tasks.await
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
            onProgress(10, "Checking text layer...")
            val stripper = PDFTextStripper()
            var extractedText = stripper.getText(doc).trim()

            if (extractedText.isEmpty()) {
                onProgress(20, "No text layer found. Running ML Kit Text Recognition...")
                val pfd = ParcelFileDescriptor.open(params.inputFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                val pageCount = renderer.pageCount
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val sb = StringBuilder()

                for (i in 0 until pageCount) {
                    if (!coroutineScope { isActive }) {
                        renderer.close()
                        pfd.close()
                        throw AppError.Cancelled
                    }

                    val page = renderer.openPage(i)
                    val width = (page.width * 2).coerceAtLeast(1200)
                    val height = (page.height * 2).coerceAtLeast(1600)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()

                    val inputImage = InputImage.fromBitmap(bitmap, 0)
                    val result = recognizer.process(inputImage).await()
                    if (result.text.isNotBlank()) {
                        sb.append(result.text).append("\n\n")
                    }
                    bitmap.recycle()

                    val progress = 20 + ((i + 1) * 60) / pageCount
                    onProgress(progress, "Recognizing text on page ${i + 1} of $pageCount...")
                }
                renderer.close()
                pfd.close()
                extractedText = sb.toString().trim()
            }

            if (extractedText.isEmpty()) {
                throw AppError.Unknown(Exception("No readable text found"))
            }

            onProgress(90, "Writing extracted text...")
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
