package com.adeelit.pdf.feature.pdftoword

import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface PdfToWordUiState {
    object Empty : PdfToWordUiState
    data class LoadingFile(val uriString: String) : PdfToWordUiState

    data class Ready(
        val documentInfo: PdfDocumentInfo,
        val isPasswordRequired: Boolean = false,
        val passwordError: String? = null
    ) : PdfToWordUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : PdfToWordUiState

    data class Success(val jobOutput: JobOutput) : PdfToWordUiState

    data class Error(val appError: AppError) : PdfToWordUiState
}
