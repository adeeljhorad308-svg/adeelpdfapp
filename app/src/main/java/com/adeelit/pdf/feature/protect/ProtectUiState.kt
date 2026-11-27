package com.adeelit.pdf.feature.protect

import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface ProtectUiState {
    object Empty : ProtectUiState
    data class LoadingFile(val uriString: String) : ProtectUiState

    data class Ready(
        val documentInfo: PdfDocumentInfo,
        val password: String = "",
        val confirmPassword: String = "",
        val allowPrinting: Boolean = true,
        val allowExtraction: Boolean = true,
        val isPasswordRequired: Boolean = false,
        val passwordError: String? = null
    ) : ProtectUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : ProtectUiState

    data class Success(val jobOutput: JobOutput) : ProtectUiState

    data class Error(val appError: AppError) : ProtectUiState
}
