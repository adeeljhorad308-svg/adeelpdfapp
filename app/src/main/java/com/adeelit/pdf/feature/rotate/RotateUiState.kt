package com.adeelit.pdf.feature.rotate

import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface RotateUiState {
    object Empty : RotateUiState
    data class LoadingFile(val uriString: String) : RotateUiState

    data class Ready(
        val documentInfo: PdfDocumentInfo,
        /** Extra clockwise degrees per page (0, 90, 180 or 270). Starts as "no change". */
        val rotations: List<Int> = RotationPlan.empty(documentInfo.pageCount),
        val isPasswordRequired: Boolean = false,
        val passwordError: String? = null
    ) : RotateUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : RotateUiState

    data class Success(val jobOutput: JobOutput) : RotateUiState

    data class Error(val appError: AppError) : RotateUiState
}
