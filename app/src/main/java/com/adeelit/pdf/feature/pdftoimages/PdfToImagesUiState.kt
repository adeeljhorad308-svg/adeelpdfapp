package com.adeelit.pdf.feature.pdftoimages

import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.PdfDocumentInfo

/** How sharp the exported pictures are. [jpegQuality] is the JPEG setting used when saving. */
enum class ImageQuality(val jpegQuality: Int, val label: String) {
    SMALL(60, "Small files"),
    BALANCED(85, "Balanced"),
    BEST(95, "Best quality")
}

sealed interface PdfToImagesUiState {
    data object Idle : PdfToImagesUiState
    data class FileSelected(
        val documentInfo: PdfDocumentInfo,
        /** Zero-based pages to export; every page is ticked at first. */
        val selectedPages: Set<Int>,
        val quality: ImageQuality = ImageQuality.BALANCED
    ) : PdfToImagesUiState
    data class Processing(val progressPercent: Int, val statusMessage: String) : PdfToImagesUiState
    data class Success(val jobOutput: JobOutput) : PdfToImagesUiState
    data class Error(val appError: AppError) : PdfToImagesUiState
}

/** Text of the bottom button, for example "Export 3 pictures". */
internal fun exportButtonLabel(selectedCount: Int): String = when (selectedCount) {
    0 -> "Export pictures"
    1 -> "Export 1 picture"
    else -> "Export $selectedCount pictures"
}
