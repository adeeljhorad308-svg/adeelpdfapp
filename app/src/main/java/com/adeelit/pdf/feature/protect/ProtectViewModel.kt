package com.adeelit.pdf.feature.protect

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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

sealed interface ProtectUiEvent {
    data class ShowToast(val message: String) : ProtectUiEvent
}

@HiltViewModel
class ProtectViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProtectUiState>(ProtectUiState.Empty)
    val uiState: StateFlow<ProtectUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<ProtectUiEvent>(Channel.BUFFERED)
    val uiEvent = _uiEvent.receiveAsFlow()

    private var currentUri: Uri? = null
    private var currentPassword: String? = null
    private var protectJob: Job? = null

    fun loadPdf(uri: Uri, password: String? = null) {
        currentUri = uri
        if (password != null) {
            currentPassword = password
        }

        viewModelScope.launch {
            _uiState.value = ProtectUiState.LoadingFile(uri.toString())
            try {
                val docInfo = fileRepository.inspectPdf(uri, password ?: currentPassword)
                _uiState.value = ProtectUiState.Ready(
                    documentInfo = docInfo,
                    isPasswordRequired = false,
                    passwordError = null
                )
            } catch (e: AppError.PasswordRequired) {
                _uiState.value = ProtectUiState.Ready(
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
                val currentReady = _uiState.value as? ProtectUiState.Ready
                if (currentReady != null) {
                    _uiState.value = currentReady.copy(
                        isPasswordRequired = true,
                        passwordError = context.getString(R.string.vm_incorrect_password)
                    )
                }
            } catch (e: AppError) {
                _uiState.value = ProtectUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error loading PDF for protection")
                _uiState.value = ProtectUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun setPassword(password: String) {
        _uiState.update { state ->
            if (state is ProtectUiState.Ready) state.copy(password = password) else state
        }
    }

    fun setConfirmPassword(confirm: String) {
        _uiState.update { state ->
            if (state is ProtectUiState.Ready) state.copy(confirmPassword = confirm) else state
        }
    }

    fun setAllowPrinting(allow: Boolean) {
        _uiState.update { state ->
            if (state is ProtectUiState.Ready) state.copy(allowPrinting = allow) else state
        }
    }

    fun setAllowExtraction(allow: Boolean) {
        _uiState.update { state ->
            if (state is ProtectUiState.Ready) state.copy(allowExtraction = allow) else state
        }
    }

    fun submitPassword(password: String) {
        currentUri?.let { uri ->
            loadPdf(uri, password)
        }
    }

    fun startProtection() {
        val currentState = _uiState.value as? ProtectUiState.Ready ?: return
        val docInfo = currentState.documentInfo

        if (currentState.password.isBlank() || currentState.password != currentState.confirmPassword) {
            viewModelScope.launch {
                _uiEvent.send(ProtectUiEvent.ShowToast(context.getString(R.string.vm_passwords_mismatch)))
            }
            return
        }

        protectJob = viewModelScope.launch {
            _uiState.value = ProtectUiState.Processing(0, context.getString(R.string.vm_encrypting))
            try {
                val output = pdfJobRunner.runProtectJob(
                    docInfo = docInfo,
                    ownerPassword = currentState.password,
                    userPassword = currentState.password,
                    allowPrinting = currentState.allowPrinting,
                    allowExtraction = currentState.allowExtraction,
                    password = currentPassword
                ) { percent, msg ->
                    _uiState.value = ProtectUiState.Processing(percent, msg)
                }
                _uiState.value = ProtectUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = ProtectUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error executing protect job")
                _uiState.value = ProtectUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        protectJob?.cancel()
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = ProtectUiState.Empty
        }
    }

    fun clearSelectedFile() {
        currentUri = null
        currentPassword = null
        _uiState.value = ProtectUiState.Empty
    }

    fun retryAfterError() {
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = ProtectUiState.Empty
        }
    }
}
