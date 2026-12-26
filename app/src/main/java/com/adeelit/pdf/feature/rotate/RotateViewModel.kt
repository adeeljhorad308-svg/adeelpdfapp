package com.adeelit.pdf.feature.rotate

import com.adeelit.pdf.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.pdf.params.RotationAngle
import com.adeelit.pdf.core.pdf.params.RotationTargetPages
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

sealed interface RotateUiEvent {
    data class ShowToast(val message: String) : RotateUiEvent
}

@HiltViewModel
class RotateViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<RotateUiState>(RotateUiState.Empty)
    val uiState: StateFlow<RotateUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<RotateUiEvent>(Channel.BUFFERED)
    val uiEvent = _uiEvent.receiveAsFlow()

    private var currentUri: Uri? = null
    private var currentPassword: String? = null
    private var rotateJob: Job? = null

    fun loadPdf(uri: Uri, password: String? = null) {
        currentUri = uri
        if (password != null) {
            currentPassword = password
        }

        viewModelScope.launch {
            _uiState.value = RotateUiState.LoadingFile(uri.toString())
            try {
                val docInfo = fileRepository.inspectPdf(uri, password ?: currentPassword)
                _uiState.value = RotateUiState.Ready(
                    documentInfo = docInfo,
                    isPasswordRequired = false,
                    passwordError = null
                )
            } catch (e: AppError.PasswordRequired) {
                _uiState.value = RotateUiState.Ready(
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
                val currentReady = _uiState.value as? RotateUiState.Ready
                if (currentReady != null) {
                    _uiState.value = currentReady.copy(
                        isPasswordRequired = true,
                        passwordError = context.getString(R.string.vm_incorrect_password_retry)
                    )
                }
            } catch (e: AppError) {
                _uiState.value = RotateUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Unexpected error loading PDF")
                _uiState.value = RotateUiState.Error(AppError.Unknown(e))
            }
        }
    }

    /** Turns every page; [delta] is 90 for right and -90 for left. */
    fun rotateAll(delta: Int) {
        _uiState.update { state ->
            if (state is RotateUiState.Ready) state.copy(rotations = RotationPlan.rotateAll(state.rotations, delta)) else state
        }
    }

    /** Turns one page 90 degrees to the right. */
    fun rotatePage(index: Int) {
        _uiState.update { state ->
            if (state is RotateUiState.Ready) state.copy(rotations = RotationPlan.rotatePage(state.rotations, index, 90)) else state
        }
    }

    fun resetRotations() {
        _uiState.update { state ->
            if (state is RotateUiState.Ready) state.copy(rotations = RotationPlan.empty(state.documentInfo.pageCount)) else state
        }
    }

    fun submitPassword(password: String) {
        currentUri?.let { uri ->
            loadPdf(uri, password)
        }
    }

    fun startRotation() {
        val currentState = _uiState.value as? RotateUiState.Ready ?: return
        val docInfo = currentState.documentInfo

        if (RotationPlan.changedPageCount(currentState.rotations) == 0) {
            viewModelScope.launch {
                _uiEvent.send(RotateUiEvent.ShowToast(context.getString(R.string.vm_turn_page_first)))
            }
            return
        }
        val pageRotations = RotationPlan.toEngineMap(currentState.rotations)

        rotateJob = viewModelScope.launch {
            _uiState.value = RotateUiState.Processing(
                progressPercent = 0,
                statusMessage = context.getString(R.string.vm_preparing_document)
            )

            try {
                val output = pdfJobRunner.runRotateJob(
                    docInfo = docInfo,
                    angle = RotationAngle.CLOCKWISE_90,
                    targetPages = RotationTargetPages.ALL,
                    customPages = "",
                    password = currentPassword,
                    pageRotations = pageRotations
                ) { percent, msg ->
                    _uiState.value = RotateUiState.Processing(
                        progressPercent = percent,
                        statusMessage = msg
                    )
                }

                _uiState.value = RotateUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = RotateUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error starting rotation job")
                _uiState.value = RotateUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        rotateJob?.cancel()
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = RotateUiState.Empty
        }
    }

    fun clearSelectedFile() {
        currentUri = null
        currentPassword = null
        _uiState.value = RotateUiState.Empty
    }

    fun retryAfterError() {
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = RotateUiState.Empty
        }
    }
}
