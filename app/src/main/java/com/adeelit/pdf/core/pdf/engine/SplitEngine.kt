package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import com.adeelit.pdf.core.pdf.PageRangeParser
import com.adeelit.pdf.core.pdf.params.SplitMode
import com.adeelit.pdf.core.pdf.params.SplitParams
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
class SplitEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<SplitParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: SplitParams,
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
            Timber.e(e, "Error loading document for splitting")
            throw AppError.CorruptedFile
        }

        try {
            val totalPages = doc.numberOfPages
            if (totalPages <= 0) throw AppError.CorruptedFile

            params.outputDir.mkdirs()
            val firstOutputFile = File(params.outputDir, "split_output_1.pdf")

            when (params.mode) {
                SplitMode.CUSTOM_RANGES, SplitMode.SELECT_PAGES -> {
                    val indicesToExtract = if (params.mode == SplitMode.CUSTOM_RANGES) {
                        PageRangeParser.parsePageRanges(params.customRanges, totalPages).toList()
                    } else {
                        params.selectedPageIndices.sorted()
                    }

                    if (indicesToExtract.isEmpty()) {
                        throw AppError.CorruptedFile
                    }

                    onProgress(50, "Extracting pages...")
                    val newDoc = PDDocument()
                    for (index in indicesToExtract) {
                        if (!coroutineScope { isActive }) {
                            newDoc.close()
                            throw AppError.Cancelled
                        }
                        if (index in 0 until totalPages) {
                            newDoc.addPage(doc.getPage(index))
                        }
                    }

                    newDoc.save(firstOutputFile)
                    newDoc.close()
                }

                SplitMode.EVERY_N_PAGES -> {
                    val step = params.pagesPerSplit.coerceAtLeast(1)
                    var fileIndex = 1
                    var i = 0

                    while (i < totalPages) {
                        if (!coroutineScope { isActive }) throw AppError.Cancelled

                        val newDoc = PDDocument()
                        val end = (i + step).coerceAtMost(totalPages)
                        for (p in i until end) {
                            newDoc.addPage(doc.getPage(p))
                        }

                        val outFile = File(params.outputDir, "split_part_$fileIndex.pdf")
                        newDoc.save(outFile)
                        newDoc.close()

                        val progress = ((i + 1) * 100) / totalPages
                        onProgress(progress, "Splitting part $fileIndex...")

                        fileIndex++
                        i = end
                    }
                }
            }

            onProgress(100, "Split complete")
            firstOutputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error during split process")
            throw AppError.Unknown(e)
        } finally {
            try {
                doc.close()
            } catch (e: Exception) {
                Timber.w(e, "Error closing source doc")
            }
        }
    }
}
