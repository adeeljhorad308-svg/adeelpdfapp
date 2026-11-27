package com.adeelit.pdf.feature.imagesepdf

import android.net.Uri
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput

sealed interface ImagesToPdfUiState {
    data class Ready(
        val selectedUris: List<Uri> = emptyList()
    ) : ImagesToPdfUiState

    data class Processing(
        val progressPercent: Int = 0,
        val statusMessage: String = ""
    ) : ImagesToPdfUiState

    data class Success(val jobOutput: JobOutput) : ImagesToPdfUiState

    data class Error(val appError: AppError) : ImagesToPdfUiState
}
