package com.adeelit.pdf.feature.unlock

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

sealed interface UnlockUiEvent {
    data class ShowToast(val message: String) : UnlockUiEvent
}

@HiltViewModel
class UnlockViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<UnlockUiState>(UnlockUiState.Empty)
    val uiState: StateFlow<UnlockUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<UnlockUiEvent>(Channel.BUFFERED)
    val uiEvent = _uiEvent.receiveAsFlow()

    private var currentUri: Uri? = null
    private var unlockJob: Job? = null

    fun loadPdf(uri: Uri, password: String? = null, thenUnlock: Boolean = false) {
        currentUri = uri

        viewModelScope.launch {
            if (_uiState.value !is UnlockUiState.Ready) {
                _uiState.value = UnlockUiState.LoadingFile(uri.toString())
            }
            try {
                val docInfo = fileRepository.inspectPdf(uri, password)
                _uiState.value = UnlockUiState.Ready(
                    documentInfo = docInfo,
                    password = password ?: "",
                    isPasswordRequired = false,
                    passwordError = null
                )
                // The password was just typed in the dialog and it is right: go on without another tap.
                if (thenUnlock && docInfo.isEncrypted) startUnlock()
            } catch (e: AppError.PasswordRequired) {
                val docInfo = try {
                    fileRepository.getDocumentInfo(uri)
                } catch (_: Exception) {
                    com.adeelit.pdf.domain.model.PdfDocumentInfo(
                        uri = uri,
                        fileName = uri.lastPathSegment ?: "document.pdf",
                        fileSize = 0L,
                        isEncrypted = true
                    )
                }
                _uiState.value = UnlockUiState.Ready(
                    documentInfo = docInfo,
                    password = password ?: "",
                    isPasswordRequired = true,
                    passwordError = null
                )
            } catch (e: AppError.WrongPassword) {
                val docInfo = (_uiState.value as? UnlockUiState.Ready)?.documentInfo ?: try {
                    fileRepository.getDocumentInfo(uri)
                } catch (_: Exception) {
                    com.adeelit.pdf.domain.model.PdfDocumentInfo(
                        uri = uri,
                        fileName = uri.lastPathSegment ?: "document.pdf",
                        fileSize = 0L,
                        isEncrypted = true
                    )
                }
                _uiState.value = UnlockUiState.Ready(
                    documentInfo = docInfo,
                    password = password ?: "",
                    isPasswordRequired = true,
                    passwordError = context.getString(R.string.vm_incorrect_password)
                )
            } catch (e: AppError) {
                _uiState.value = UnlockUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error loading PDF for unlocking")
                _uiState.value = UnlockUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun setPassword(password: String) {
        _uiState.update { state ->
            if (state is UnlockUiState.Ready) state.copy(password = password) else state
        }
    }

    fun submitPassword(password: String) {
        setPassword(password)
        currentUri?.let { uri ->
            loadPdf(uri, password, thenUnlock = true)
        }
    }

    fun startUnlock() {
        val currentState = _uiState.value as? UnlockUiState.Ready ?: return
        val docInfo = currentState.documentInfo

        if (currentState.password.isBlank()) {
            viewModelScope.launch {
                _uiEvent.send(UnlockUiEvent.ShowToast(context.getString(R.string.vm_enter_pdf_password)))
            }
            return
        }

        unlockJob = viewModelScope.launch {
            _uiState.value = UnlockUiState.Processing(0, context.getString(R.string.vm_removing_password))
            try {
                val output = pdfJobRunner.runUnlockJob(
                    docInfo = docInfo,
                    password = currentState.password
                ) { percent, msg ->
                    _uiState.value = UnlockUiState.Processing(percent, msg)
                }
                _uiState.value = UnlockUiState.Success(output)
            } catch (e: AppError.WrongPassword) {
                _uiState.value = currentState.copy(
                    isPasswordRequired = true,
                    passwordError = context.getString(R.string.vm_incorrect_password)
                )
            } catch (e: AppError) {
                _uiState.value = UnlockUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error executing unlock job")
                _uiState.value = UnlockUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        unlockJob?.cancel()
        currentUri?.let { uri ->
            loadPdf(uri)
        } ?: run {
            _uiState.value = UnlockUiState.Empty
        }
    }

    fun clearSelectedFile() {
        currentUri = null
        _uiState.value = UnlockUiState.Empty
    }

    fun retryAfterError() {
        currentUri?.let { uri ->
            loadPdf(uri)
        } ?: run {
            _uiState.value = UnlockUiState.Empty
        }
    }
}
