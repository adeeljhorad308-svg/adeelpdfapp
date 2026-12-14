package com.adeelit.pdf.feature.sign

import android.graphics.Bitmap
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface SignUiState {
    data object Idle : SignUiState
    data class FileSelected(
        val documentInfo: PdfDocumentInfo,
        val savedSignatureBitmap: Bitmap? = null,
        val targetPageIndex: Int = 0,
        val normX: Float = 0.5f,
        val normY: Float = 0.75f,
        val normWidth: Float = 0.3f,
        val repeatMode: String = "SINGLE",
        val isDrawingMode: Boolean = false
    ) : SignUiState
    data class Processing(val progressPercent: Int, val statusMessage: String) : SignUiState
    data class Success(val jobOutput: JobOutput) : SignUiState
    data class Error(val appError: AppError) : SignUiState
}
