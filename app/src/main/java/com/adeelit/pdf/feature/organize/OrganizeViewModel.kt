package com.adeelit.pdf.feature.organize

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

sealed interface OrganizeUiEvent {
    data class ShowToast(val message: String) : OrganizeUiEvent
}

@HiltViewModel
class OrganizeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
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
                        fileName = context.getString(R.string.vm_protected_pdf),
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
                        passwordError = context.getString(R.string.vm_incorrect_password)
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

    fun toggleSelected(pageId: Int) {
        _uiState.update { state ->
            if (state is OrganizeUiState.Ready) {
                state.copy(selected = if (pageId in state.selected) state.selected - pageId else state.selected + pageId)
            } else state
        }
    }

    fun clearSelection() {
        _uiState.update { state ->
            if (state is OrganizeUiState.Ready) state.copy(selected = emptySet()) else state
        }
    }

    /** Moves the single selected page one place earlier. */
    fun moveSelectedEarlier() {
        _uiState.update { state ->
            val id = (state as? OrganizeUiState.Ready)?.selected?.singleOrNull()
            if (state is OrganizeUiState.Ready && id != null) state.copy(pageOrder = OrganizeOps.moveEarlier(state.pageOrder, id)) else state
        }
    }

    /** Moves the single selected page one place later. */
    fun moveSelectedLater() {
        _uiState.update { state ->
            val id = (state as? OrganizeUiState.Ready)?.selected?.singleOrNull()
            if (state is OrganizeUiState.Ready && id != null) state.copy(pageOrder = OrganizeOps.moveLater(state.pageOrder, id)) else state
        }
    }

    fun rotateSelected() {
        _uiState.update { state ->
            if (state is OrganizeUiState.Ready) state.copy(rotations = OrganizeOps.rotate(state.rotations, state.selected)) else state
        }
    }

    fun deleteSelected() {
        _uiState.update { state ->
            if (state is OrganizeUiState.Ready) {
                val newOrder = OrganizeOps.delete(state.pageOrder, state.selected)
                state.copy(
                    pageOrder = newOrder,
                    selected = emptySet(),
                    rotations = state.rotations.filterKeys { it in newOrder }
                )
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
            _uiState.value = OrganizeUiState.Processing(0, context.getString(R.string.vm_saving_organized))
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
