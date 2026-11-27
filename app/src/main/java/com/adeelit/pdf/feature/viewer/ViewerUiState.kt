package com.adeelit.pdf.feature.viewer

import android.net.Uri
import com.adeelit.pdf.core.pdf.PdfSearchMatch
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.PdfDocumentInfo

sealed interface ViewerUiState {
    data class Loading(val uri: Uri) : ViewerUiState

    data class PasswordRequired(
        val uri: Uri,
        val errorMessage: String? = null
    ) : ViewerUiState

    data class Ready(
        val documentInfo: PdfDocumentInfo,
        val currentPageIndex: Int = 0,
        val barsVisible: Boolean = true,
        val isNightMode: Boolean = false,
        val isSearchActive: Boolean = false,
        val searchQuery: String = "",
        val searchResults: List<PdfSearchMatch> = emptyList(),
        val currentMatchIndex: Int = 0,
        val isScannedPdf: Boolean = false,
        val showJumpToPageDialog: Boolean = false,
        val showFileInfoDialog: Boolean = false,
        val showToolsSheet: Boolean = false
    ) : ViewerUiState {
        val totalPages: Int get() = documentInfo.pageCount
        val pagePillText: String get() = "${currentPageIndex + 1} / $totalPages"
    }

    data class Error(val appError: AppError) : ViewerUiState
}
