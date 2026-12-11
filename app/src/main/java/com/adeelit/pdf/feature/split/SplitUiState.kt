package com.adeelit.pdf.feature.split

import com.adeelit.pdf.core.pdf.params.SplitMode
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface SplitUiState {
    object Empty : SplitUiState
    data class LoadingFile(val uriString: String) : SplitUiState

    data class Ready(
        val documentInfo: PdfDocumentInfo,
        val mode: SplitMode = SplitMode.SELECT_PAGES,
        val selectedPages: Set<Int> = emptySet(),
        val customRanges: String = "",
        val pagesPerSplit: Int = 1,
        val isPasswordRequired: Boolean = false,
        val passwordError: String? = null
    ) : SplitUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : SplitUiState

    data class Success(val jobOutput: JobOutput) : SplitUiState

    data class Error(val appError: AppError) : SplitUiState
}
