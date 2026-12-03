package com.adeelit.pdf.feature.pdftoimages

import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface PdfToImagesUiState {
    data object Idle : PdfToImagesUiState
    data class FileSelected(val documentInfo: PdfDocumentInfo, val quality: Int = 85) : PdfToImagesUiState
    data class Processing(val progressPercent: Int, val statusMessage: String) : PdfToImagesUiState
    data class Success(val jobOutput: JobOutput) : PdfToImagesUiState
    data class Error(val appError: AppError) : PdfToImagesUiState
}
