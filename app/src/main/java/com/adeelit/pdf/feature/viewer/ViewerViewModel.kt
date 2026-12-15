package com.adeelit.pdf.feature.viewer

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.pdf.PdfRendererManager
import com.adeelit.pdf.core.pdf.PdfSearchEngine
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.repository.FileRepository
import com.adeelit.pdf.domain.model.AppError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import javax.inject.Inject

@HiltViewModel
class ViewerViewModel @Inject constructor(
    private val fileRepository: FileRepository,
    private val pdfRendererManager: PdfRendererManager,
    private val pdfSearchEngine: PdfSearchEngine,
    private val pdfHistoryDao: PdfHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow<ViewerUiState>(ViewerUiState.Loading(Uri.EMPTY))
    val uiState: StateFlow<ViewerUiState> = _uiState.asStateFlow()

    private var currentUri: Uri? = null
    private var currentPassword: String? = null
    private var localFile: File? = null
    private var searchJob: Job? = null

    fun loadPdf(uri: Uri, password: String? = null) {
        currentUri = uri
        if (password != null) {
            currentPassword = password
        }

        viewModelScope.launch {
            _uiState.value = ViewerUiState.Loading(uri)
            try {
                val docInfo = fileRepository.inspectPdf(uri, password ?: currentPassword)
                val cachePath = docInfo.localCachePath ?: throw AppError.CorruptedFile
                val file = File(cachePath)
                localFile = file

                val pageCount = pdfRendererManager.openFile(file)
                if (pageCount <= 0) {
                    throw AppError.CorruptedFile
                }

                _uiState.value = ViewerUiState.Ready(
                    documentInfo = docInfo.copy(pageCount = pageCount)
                )
            } catch (e: AppError.PasswordRequired) {
                _uiState.value = ViewerUiState.PasswordRequired(uri)
            } catch (e: AppError.WrongPassword) {
                _uiState.value = ViewerUiState.PasswordRequired(uri, "Incorrect password")
            } catch (e: AppError) {
                _uiState.value = ViewerUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error loading PDF in ViewerViewModel")
                _uiState.value = ViewerUiState.Error(AppError.Unknown(e))
            }
        }
    }

    suspend fun getPageBitmap(pageIndex: Int, targetWidthPx: Int, isNightMode: Boolean): Bitmap? {
        return pdfRendererManager.renderPage(pageIndex, targetWidthPx, isNightMode)
    }

    fun onPageChanged(pageIndex: Int) {
        _uiState.update { state ->
            if (state is ViewerUiState.Ready) state.copy(currentPageIndex = pageIndex) else state
        }
    }

    fun setBarsVisibility(visible: Boolean) {
        _uiState.update { state ->
            if (state is ViewerUiState.Ready) state.copy(barsVisible = visible) else state
        }
    }

    fun toggleBarsVisibility() {
        _uiState.update { state ->
            if (state is ViewerUiState.Ready) state.copy(barsVisible = !state.barsVisible) else state
        }
    }

    fun toggleNightMode() {
        _uiState.update { state ->
            if (state is ViewerUiState.Ready) state.copy(isNightMode = !state.isNightMode) else state
        }
    }

    fun toggleSearch() {
        _uiState.update { state ->
            if (state is ViewerUiState.Ready) {
                val nextActive = !state.isSearchActive
                if (!nextActive) {
                    state.copy(isSearchActive = false, searchQuery = "", searchResults = emptyList(), currentMatchIndex = 0)
                } else {
                    state.copy(isSearchActive = true)
                }
            } else state
        }
    }

    fun onSearchQueryChanged(query: String) {
        val state = _uiState.value as? ViewerUiState.Ready ?: return
        _uiState.value = state.copy(searchQuery = query)

        searchJob?.cancel()
        if (query.trim().isEmpty()) {
            _uiState.value = state.copy(searchQuery = "", searchResults = emptyList(), currentMatchIndex = 0)
            return
        }

        val file = localFile ?: return
        searchJob = viewModelScope.launch {
            val result = pdfSearchEngine.search(file, query, currentPassword)
            val currentState = _uiState.value as? ViewerUiState.Ready ?: return@launch
            val firstMatchPageIndex = result.matches.firstOrNull()?.pageIndex ?: currentState.currentPageIndex

            _uiState.value = currentState.copy(
                searchResults = result.matches,
                currentMatchIndex = 0,
                isScannedPdf = result.isScannedPdf,
                currentPageIndex = firstMatchPageIndex
            )
        }
    }

    fun nextSearchResult() {
        val state = _uiState.value as? ViewerUiState.Ready ?: return
        if (state.searchResults.isEmpty()) return
        val nextIndex = (state.currentMatchIndex + 1) % state.searchResults.size
        val match = state.searchResults[nextIndex]
        _uiState.value = state.copy(
            currentMatchIndex = nextIndex,
            currentPageIndex = match.pageIndex
        )
    }

    fun previousSearchResult() {
        val state = _uiState.value as? ViewerUiState.Ready ?: return
        if (state.searchResults.isEmpty()) return
        val prevIndex = if (state.currentMatchIndex - 1 < 0) state.searchResults.size - 1 else state.currentMatchIndex - 1
        val match = state.searchResults[prevIndex]
        _uiState.value = state.copy(
            currentMatchIndex = prevIndex,
            currentPageIndex = match.pageIndex
        )
    }

    fun showJumpToPageDialog(show: Boolean) {
        _uiState.update { state ->
            if (state is ViewerUiState.Ready) state.copy(showJumpToPageDialog = show) else state
        }
    }

    fun jumpToPage(targetPageNumber: Int) {
        val state = _uiState.value as? ViewerUiState.Ready ?: return
        val zeroIndex = (targetPageNumber - 1).coerceIn(0, state.totalPages - 1)
        _uiState.value = state.copy(
            currentPageIndex = zeroIndex,
            showJumpToPageDialog = false
        )
    }

    fun showFileInfoDialog(show: Boolean) {
        _uiState.update { state ->
            if (state is ViewerUiState.Ready) state.copy(showFileInfoDialog = show) else state
        }
    }

    fun showToolsSheet(show: Boolean) {
        _uiState.update { state ->
            if (state is ViewerUiState.Ready) state.copy(showToolsSheet = show) else state
        }
    }

    fun renamePdf(newName: String) {
        val state = _uiState.value as? ViewerUiState.Ready ?: return
        val uri = currentUri ?: return
        viewModelScope.launch {
            val item = pdfHistoryDao.getByFileUri(uri.toString())
            if (item != null) {
                pdfHistoryDao.updateFileNameAndPath(
                    id = item.id,
                    newName = newName,
                    newPath = item.filePath,
                    newUri = item.fileUri
                )
            }
            _uiState.value = state.copy(
                documentInfo = state.documentInfo.copy(fileName = newName)
            )
        }
    }

    fun deleteToTrash(onDeleted: () -> Unit) {
        val uri = currentUri ?: return
        viewModelScope.launch {
            val item = pdfHistoryDao.getByFileUri(uri.toString())
            if (item != null) {
                pdfHistoryDao.deleteById(item.id)
            }
            onDeleted()
        }
    }

    fun submitPassword(password: String) {
        currentUri?.let { uri ->
            loadPdf(uri, password)
        }
    }

    override fun onCleared() {
        super.onCleared()
        // The viewer's working copy (unprotected for a password-protected file) is removed when the viewer closes.
        val folder = localFile?.parentFile?.takeIf { it.name.startsWith("temp_") }
        viewModelScope.launch {
            pdfRendererManager.close()
        }
        Thread { folder?.deleteRecursively() }.start()
    }
}
