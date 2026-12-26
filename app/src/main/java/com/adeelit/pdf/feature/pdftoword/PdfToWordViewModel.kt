package com.adeelit.pdf.feature.pdftoword

import com.adeelit.pdf.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.work.PdfJobRunner
import com.adeelit.pdf.data.repository.FileRepository
import com.adeelit.pdf.domain.model.AppError
import com.adeelit.pdf.domain.model.PdfDocumentInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class PdfToWordViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<PdfToWordUiState>(PdfToWordUiState.Empty)
    val uiState: StateFlow<PdfToWordUiState> = _uiState.asStateFlow()

    private var currentUri: Uri? = null
    private var currentPassword: String? = null
    private var convertJob: Job? = null

    fun loadPdf(uri: Uri, password: String? = null) {
        currentUri = uri
        if (password != null) {
            currentPassword = password
        }

        viewModelScope.launch {
            _uiState.value = PdfToWordUiState.LoadingFile(uri.toString())
            try {
                val docInfo = fileRepository.inspectPdf(uri, password ?: currentPassword)
                _uiState.value = PdfToWordUiState.Ready(documentInfo = docInfo)
            } catch (e: AppError.PasswordRequired) {
                _uiState.value = PdfToWordUiState.Ready(
                    documentInfo = PdfDocumentInfo(
                        uri = uri,
                        fileName = context.getString(R.string.vm_protected_pdf),
                        fileSize = 0L,
                        isEncrypted = true
                    ),
                    isPasswordRequired = true
                )
            } catch (e: AppError.WrongPassword) {
                val current = _uiState.value as? PdfToWordUiState.Ready
                if (current != null) {
                    _uiState.value = current.copy(isPasswordRequired = true, passwordError = context.getString(R.string.vm_incorrect_password))
                }
            } catch (e: AppError) {
                _uiState.value = PdfToWordUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error loading PDF for PDF to Word")
                _uiState.value = PdfToWordUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun submitPassword(password: String) {
        currentUri?.let { loadPdf(it, password) }
    }

    fun startConversion() {
        val ready = _uiState.value as? PdfToWordUiState.Ready ?: return
        convertJob = viewModelScope.launch {
            _uiState.value = PdfToWordUiState.Processing(0, context.getString(R.string.vm_starting))
            try {
                val output = pdfJobRunner.runPdfToWordJob(
                    docInfo = ready.documentInfo,
                    password = currentPassword
                ) { percent, message ->
                    _uiState.value = PdfToWordUiState.Processing(percent, message)
                }
                _uiState.value = PdfToWordUiState.Success(output)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AppError) {
                _uiState.value = PdfToWordUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error executing PDF to Word job")
                _uiState.value = PdfToWordUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        convertJob?.cancel()
        currentUri?.let { loadPdf(it, currentPassword) } ?: run { _uiState.value = PdfToWordUiState.Empty }
    }

    fun clearSelectedFile() {
        currentUri = null
        currentPassword = null
        _uiState.value = PdfToWordUiState.Empty
    }

    fun retryAfterError() {
        currentUri?.let { loadPdf(it, currentPassword) } ?: run { _uiState.value = PdfToWordUiState.Empty }
    }
}
