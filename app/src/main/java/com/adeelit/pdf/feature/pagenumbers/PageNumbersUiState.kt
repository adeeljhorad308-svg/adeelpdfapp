package com.adeelit.pdf.feature.pagenumbers

import com.adeelit.pdf.core.pdf.params.PageNumberFormat
import com.adeelit.pdf.core.pdf.params.PageNumberPosition
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface PageNumbersUiState {
    data object Idle : PageNumbersUiState
    data class FileSelected(
        val documentInfo: PdfDocumentInfo,
        val position: PageNumberPosition = PageNumberPosition.BOTTOM_CENTER,
        val startNumber: Int = 1,
        val format: PageNumberFormat = PageNumberFormat.PAGE_N_OF_M
    ) : PageNumbersUiState
    data class Processing(val progressPercent: Int, val statusMessage: String) : PageNumbersUiState
    data class Success(val jobOutput: JobOutput) : PageNumbersUiState
    data class Error(val appError: AppError) : PageNumbersUiState
}
