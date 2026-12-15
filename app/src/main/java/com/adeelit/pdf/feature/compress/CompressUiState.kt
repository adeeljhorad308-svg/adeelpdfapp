package com.adeelit.pdf.feature.compress

import com.adeelit.pdf.core.pdf.engine.CompressAnalysis
import com.adeelit.pdf.core.pdf.params.CompressionLevel
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface CompressUiState {
    object Empty : CompressUiState
    data class LoadingFile(val uriString: String) : CompressUiState

    data class Ready(
        val documentInfo: PdfDocumentInfo,
        val level: CompressionLevel = CompressionLevel.RECOMMENDED,
        val isPasswordRequired: Boolean = false,
        val passwordError: String? = null,
        /** Measured per-level sizes; null while the file is still being analysed. */
        val analysis: CompressAnalysis? = null,
        val analysisFailed: Boolean = false
    ) : CompressUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : CompressUiState

    data class Success(val jobOutput: JobOutput) : CompressUiState

    data class Error(val appError: AppError) : CompressUiState
}
