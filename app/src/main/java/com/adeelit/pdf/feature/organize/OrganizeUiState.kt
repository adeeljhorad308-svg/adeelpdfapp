package com.adeelit.pdf.feature.organize

import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface OrganizeUiState {
    object Empty : OrganizeUiState
    data class LoadingFile(val uriString: String) : OrganizeUiState

    data class Ready(
        val documentInfo: PdfDocumentInfo,
        val pageOrder: List<Int> = emptyList(),
        val rotations: Map<Int, Int> = emptyMap(),
        /** Original page indexes the user has tapped. */
        val selected: Set<Int> = emptySet(),
        val isPasswordRequired: Boolean = false,
        val passwordError: String? = null
    ) : OrganizeUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : OrganizeUiState

    data class Success(val jobOutput: JobOutput) : OrganizeUiState

    data class Error(val appError: AppError) : OrganizeUiState
}
