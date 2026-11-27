package com.adeelit.pdf.feature.organize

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

sealed interface OrganizeUiEvent {
    data class ShowToast(val message: String) : OrganizeUiEvent
}

@HiltViewModel
class OrganizeViewModel @Inject constructor(
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<OrganizeUiState>(OrganizeUiState.Empty)
    val uiState: StateFlow<OrganizeUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<OrganizeUiEvent>(Channel.BUFFERED)
    val uiEvent = _uiEvent.receiveAsFlow()

    private var currentUri: Uri? = null
    private var currentPassword: String? = null
    private var organizeJob: Job? = null

    fun loadPdf(uri: Uri, password: String? = null) {
        currentUri = uri
        if (password != null) {
            currentPassword = password
        }

        viewModelScope.launch {
            _uiState.value = OrganizeUiState.LoadingFile(uri.toString())
            try {
                val docInfo = fileRepository.inspectPdf(uri, password ?: currentPassword)
                val initialOrder = (0 until docInfo.pageCount).toList()
                _uiState.value = OrganizeUiState.Ready(
                    documentInfo = docInfo,
                    pageOrder = initialOrder,
                    rotations = emptyMap(),
                    isPasswordRequired = false,
                    passwordError = null
                )
            } catch (e: AppError.PasswordRequired) {
                _uiState.value = OrganizeUiState.Ready(
                    documentInfo = com.adeelit.pdf.domain.model.PdfDocumentInfo(
                        uri = uri,
                        fileName = "Protected PDF",
                        fileSize = 0L,
                        isEncrypted = true
                    ),
                    isPasswordRequired = true,
                    passwordError = null
                )
            } catch (e: AppError.WrongPassword) {
                val currentReady = _uiState.value as? OrganizeUiState.Ready
                if (currentReady != null) {
                    _uiState.value = currentReady.copy(
                        isPasswordRequired = true,
                        passwordError = "Incorrect password"
                    )
                }
            } catch (e: AppError) {
                _uiState.value = OrganizeUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error loading PDF for organize")
                _uiState.value = OrganizeUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun movePageUp(index: Int) {
        _uiState.update { state ->
            if (state is OrganizeUiState.Ready && index > 0 && index < state.pageOrder.size) {
                val list = state.pageOrder.toMutableList()
                val item = list.removeAt(index)
                list.add(index - 1, item)
                state.copy(pageOrder = list)
            } else state
        }
    }

    fun movePageDown(index: Int) {
        _uiState.update { state ->
            if (state is OrganizeUiState.Ready && index >= 0 && index < state.pageOrder.size - 1) {
                val list = state.pageOrder.toMutableList()
                val item = list.removeAt(index)
                list.add(index + 1, item)
                state.copy(pageOrder = list)
            } else state
        }
    }

    fun rotatePage(pageIdx: Int) {
        _uiState.update { state ->
            if (state is OrganizeUiState.Ready) {
                val currentRotations = state.rotations.toMutableMap()
                val oldRot = currentRotations[pageIdx] ?: 0
                currentRotations[pageIdx] = (oldRot + 90) % 360
                state.copy(rotations = currentRotations)
            } else state
        }
    }

    fun deletePage(index: Int) {
        _uiState.update { state ->
            if (state is OrganizeUiState.Ready && state.pageOrder.size > 1) {
                val list = state.pageOrder.toMutableList()
                list.removeAt(index)
                state.copy(pageOrder = list)
            } else state
        }
    }

    fun submitPassword(password: String) {
        currentUri?.let { uri ->
            loadPdf(uri, password)
        }
    }

    fun startOrganize() {
        val currentState = _uiState.value as? OrganizeUiState.Ready ?: return
        val docInfo = currentState.documentInfo

        organizeJob = viewModelScope.launch {
            _uiState.value = OrganizeUiState.Processing(0, "Saving organized PDF...")
            try {
                val output = pdfJobRunner.runOrganizeJob(
                    docInfo = docInfo,
                    pageOrder = currentState.pageOrder,
                    rotations = currentState.rotations,
                    password = currentPassword
                ) { percent, msg ->
                    _uiState.value = OrganizeUiState.Processing(percent, msg)
                }
                _uiState.value = OrganizeUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = OrganizeUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error executing organize job")
                _uiState.value = OrganizeUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        organizeJob?.cancel()
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = OrganizeUiState.Empty
        }
    }

    fun clearSelectedFile() {
        currentUri = null
        currentPassword = null
        _uiState.value = OrganizeUiState.Empty
    }

    fun retryAfterError() {
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = OrganizeUiState.Empty
        }
    }
}
