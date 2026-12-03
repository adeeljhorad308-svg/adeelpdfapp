package com.adeelit.pdf.feature.watermark

import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface WatermarkUiState {
    data object Idle : WatermarkUiState
    data class FileSelected(
        val documentInfo: PdfDocumentInfo,
        val text: String = "CONFIDENTIAL",
        val fontSize: Float = 48f,
        val opacity: Float = 0.3f,
        val rotationAngleDegrees: Float = 45f
    ) : WatermarkUiState
    data class Processing(val progressPercent: Int, val statusMessage: String) : WatermarkUiState
    data class Success(val jobOutput: JobOutput) : WatermarkUiState
    data class Error(val appError: AppError) : WatermarkUiState
}
