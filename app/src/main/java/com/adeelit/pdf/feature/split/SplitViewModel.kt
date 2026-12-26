package com.adeelit.pdf.feature.split

import com.adeelit.pdf.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.pdf.PageSelection
import com.adeelit.pdf.core.pdf.params.SplitMode
import com.adeelit.pdf.core.work.PdfJobRunner
import com.adeelit.pdf.data.repository.FileRepository
import com.adeelit.pdf.domain.model.AppError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

sealed interface SplitUiEvent {
    data class ShowToast(val message: String) : SplitUiEvent
}

@HiltViewModel
class SplitViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<SplitUiState>(SplitUiState.Empty)
    val uiState: StateFlow<SplitUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<SplitUiEvent>(Channel.BUFFERED)
    val uiEvent = _uiEvent.receiveAsFlow()

    private var currentUri: Uri? = null
    private var currentPassword: String? = null
    private var splitJob: Job? = null

    fun loadPdf(uri: Uri, password: String? = null) {
        currentUri = uri
        if (password != null) {
            currentPassword = password
        }

        viewModelScope.launch {
            _uiState.value = SplitUiState.LoadingFile(uri.toString())
            try {
                val docInfo = fileRepository.inspectPdf(uri, password ?: currentPassword)
                _uiState.value = SplitUiState.Ready(
                    documentInfo = docInfo,
                    isPasswordRequired = false,
                    passwordError = null
                )
            } catch (e: AppError.PasswordRequired) {
                _uiState.value = SplitUiState.Ready(
                    documentInfo = com.adeelit.pdf.domain.model.PdfDocumentInfo(
                        uri = uri,
                        fileName = context.getString(R.string.vm_protected_pdf),
                        fileSize = 0L,
                        isEncrypted = true
                    ),
                    isPasswordRequired = true,
                    passwordError = null
                )
            } catch (e: AppError.WrongPassword) {
                val currentReady = _uiState.value as? SplitUiState.Ready
                if (currentReady != null) {
                    _uiState.value = currentReady.copy(
                        isPasswordRequired = true,
                        passwordError = context.getString(R.string.vm_incorrect_password)
                    )
                }
            } catch (e: AppError) {
                _uiState.value = SplitUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error loading PDF for split")
                _uiState.value = SplitUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun setMode(mode: SplitMode) {
        _uiState.update { state ->
            if (state is SplitUiState.Ready) state.copy(mode = mode) else state
        }
    }

    fun togglePage(index: Int) {
        _uiState.update { state ->
            if (state is SplitUiState.Ready) state.copy(selectedPages = PageSelection.toggle(state.selectedPages, index)) else state
        }
    }

    fun setSelectedPages(pages: Set<Int>) {
        _uiState.update { state ->
            if (state is SplitUiState.Ready) state.copy(selectedPages = pages) else state
        }
    }

    fun setCustomRanges(ranges: String) {
        _uiState.update { state ->
            if (state is SplitUiState.Ready) state.copy(customRanges = ranges) else state
        }
    }

    fun setPagesPerSplit(pages: Int) {
        _uiState.update { state ->
            if (state is SplitUiState.Ready) state.copy(pagesPerSplit = pages.coerceAtLeast(1)) else state
        }
    }

    fun submitPassword(password: String) {
        currentUri?.let { uri ->
            loadPdf(uri, password)
        }
    }

    fun startSplit() {
        val currentState = _uiState.value as? SplitUiState.Ready ?: return
        val docInfo = currentState.documentInfo

        if (currentState.mode == SplitMode.CUSTOM_RANGES && currentState.customRanges.isBlank()) {
            viewModelScope.launch {
                _uiEvent.send(SplitUiEvent.ShowToast(context.getString(R.string.vm_specify_ranges)))
            }
            return
        }
        if (currentState.mode == SplitMode.SELECT_PAGES && currentState.selectedPages.isEmpty()) {
            viewModelScope.launch {
                _uiEvent.send(SplitUiEvent.ShowToast(context.getString(R.string.vm_tap_pages_keep)))
            }
            return
        }

        splitJob = viewModelScope.launch {
            _uiState.value = SplitUiState.Processing(0, context.getString(R.string.vm_preparing_split))
            try {
                val output = pdfJobRunner.runSplitJob(
                    docInfo = docInfo,
                    mode = currentState.mode,
                    customRanges = currentState.customRanges,
                    pagesPerSplit = currentState.pagesPerSplit,
                    selectedPageIndices = currentState.selectedPages,
                    password = currentPassword
                ) { percent, msg ->
                    _uiState.value = SplitUiState.Processing(percent, msg)
                }
                _uiState.value = SplitUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = SplitUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error executing split job")
                _uiState.value = SplitUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        splitJob?.cancel()
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = SplitUiState.Empty
        }
    }

    fun clearSelectedFile() {
        currentUri = null
        currentPassword = null
        _uiState.value = SplitUiState.Empty
    }

    fun retryAfterError() {
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = SplitUiState.Empty
        }
    }
}
