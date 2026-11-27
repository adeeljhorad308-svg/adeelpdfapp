package com.adeelit.pdf.feature.merge

import android.net.Uri
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput

sealed interface MergeUiState {
    data class Ready(
        val selectedUris: List<Uri> = emptyList(),
        val fileNames: Map<Uri, String> = emptyMap()
    ) : MergeUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : MergeUiState

    data class Success(val jobOutput: JobOutput) : MergeUiState

    data class Error(val appError: AppError) : MergeUiState
}
