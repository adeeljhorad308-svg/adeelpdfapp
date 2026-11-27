package com.adeelit.pdf.feature.ocr

import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface OcrUiState {
    object Empty : OcrUiState
    data class LoadingFile(val uriString: String) : OcrUiState

    data class Ready(
        val documentInfo: PdfDocumentInfo,
        val isPasswordRequired: Boolean = false,
        val passwordError: String? = null
    ) : OcrUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : OcrUiState

    data class Success(val jobOutput: JobOutput) : OcrUiState

    data class Error(val appError: AppError) : OcrUiState
}
