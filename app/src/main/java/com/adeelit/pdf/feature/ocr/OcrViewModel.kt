package com.adeelit.pdf.feature.ocr

import com.adeelit.pdf.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

sealed interface OcrUiEvent {
    data class ShowToast(val message: String) : OcrUiEvent
}

@HiltViewModel
class OcrViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<OcrUiState>(OcrUiState.Empty)
    val uiState: StateFlow<OcrUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<OcrUiEvent>(Channel.BUFFERED)
    val uiEvent = _uiEvent.receiveAsFlow()

    private var currentUri: Uri? = null
    private var currentPassword: String? = null
    private var ocrJob: Job? = null

    fun loadPdf(uri: Uri, password: String? = null) {
        currentUri = uri
        if (password != null) {
            currentPassword = password
        }

        viewModelScope.launch {
            _uiState.value = OcrUiState.LoadingFile(uri.toString())
            try {
                val docInfo = fileRepository.inspectPdf(uri, password ?: currentPassword)
                _uiState.value = OcrUiState.Ready(
                    documentInfo = docInfo,
                    isPasswordRequired = false,
                    passwordError = null
                )
            } catch (e: AppError.PasswordRequired) {
                _uiState.value = OcrUiState.Ready(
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
                val currentReady = _uiState.value as? OcrUiState.Ready
                if (currentReady != null) {
                    _uiState.value = currentReady.copy(
                        isPasswordRequired = true,
                        passwordError = context.getString(R.string.vm_incorrect_password)
                    )
                }
            } catch (e: AppError) {
                _uiState.value = OcrUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error loading PDF for OCR")
                _uiState.value = OcrUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun submitPassword(password: String) {
        currentUri?.let { uri ->
            loadPdf(uri, password)
        }
    }

    fun startOcr() {
        val currentState = _uiState.value as? OcrUiState.Ready ?: return
        val docInfo = currentState.documentInfo

        ocrJob = viewModelScope.launch {
            _uiState.value = OcrUiState.Processing(0, context.getString(R.string.vm_extracting_text))
            try {
                val output = pdfJobRunner.runOcrJob(
                    docInfo = docInfo,
                    password = currentPassword
                ) { percent, msg ->
                    _uiState.value = OcrUiState.Processing(percent, msg)
                }
                _uiState.value = OcrUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = OcrUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error executing OCR job")
                _uiState.value = OcrUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        ocrJob?.cancel()
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = OcrUiState.Empty
        }
    }

    fun clearSelectedFile() {
        currentUri = null
        currentPassword = null
        _uiState.value = OcrUiState.Empty
    }

    fun retryAfterError() {
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = OcrUiState.Empty
        }
    }
}
