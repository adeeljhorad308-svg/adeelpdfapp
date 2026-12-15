package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import com.adeelit.pdf.core.pdf.params.MergeParams
import com.adeelit.pdf.domain.model.AppError
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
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
class MergeEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<MergeParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    override suspend fun process(
        params: MergeParams,
        onProgress: (percent: Int, message: String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (params.inputFiles.isEmpty()) {
            throw AppError.CorruptedFile
        }

        val merger = PDFMergerUtility()
        merger.destinationFileName = params.outputFile.absolutePath
        // Shared objects (fonts, images) of one source are kept once instead of being copied for every page.
        merger.documentMergeMode = PDFMergerUtility.DocumentMergeMode.OPTIMIZE_RESOURCES_MODE

        val totalFiles = params.inputFiles.size
        for ((index, file) in params.inputFiles.withIndex()) {
            if (!coroutineScope { isActive }) {
                throw AppError.Cancelled
            }
            if (!file.exists() || file.length() == 0L) {
                throw AppError.CorruptedFile
            }

            val progress = ((index) * 100) / totalFiles
            onProgress(progress, "Merging file ${index + 1} of $totalFiles")

            merger.addSource(file)
        }

        try {
            onProgress(90, "Finalizing merged document...")
            merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())
            params.outputFile
        } catch (e: Exception) {
            Timber.e(e, "Error merging PDF documents")
            throw AppError.Unknown(e)
        }
    }
}
