package com.adeelit.pdf.feature.unlock

import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface UnlockUiState {
    object Empty : UnlockUiState
    data class LoadingFile(val uriString: String) : UnlockUiState

    data class Ready(
        val documentInfo: PdfDocumentInfo,
        val password: String = "",
        val isPasswordRequired: Boolean = false,
        val passwordError: String? = null
    ) : UnlockUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : UnlockUiState

    data class Success(val jobOutput: JobOutput) : UnlockUiState

    data class Error(val appError: AppError) : UnlockUiState
}
