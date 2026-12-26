package com.adeelit.pdf.feature.pagenumbers

import com.adeelit.pdf.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.common.PasswordPrompt
import com.adeelit.pdf.core.pdf.params.PageNumberFormat
import com.adeelit.pdf.core.pdf.params.PageNumberPosition
import com.adeelit.pdf.core.work.PdfJobRunner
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
import javax.inject.Inject

@HiltViewModel
class PageNumbersViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<PageNumbersUiState>(PageNumbersUiState.Idle)
    val uiState: StateFlow<PageNumbersUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    private val _passwordPrompt = MutableStateFlow<PasswordPrompt?>(null)
    val passwordPrompt: StateFlow<PasswordPrompt?> = _passwordPrompt.asStateFlow()
    private var pendingUri: Uri? = null
    private var currentPassword: String? = null

    fun submitPassword(password: String) {
        pendingUri?.let { selectFile(it, password) }
    }

    fun dismissPasswordPrompt() {
        _passwordPrompt.value = null
        pendingUri = null
    }

    fun selectFile(uri: Uri, password: String? = null) {
        viewModelScope.launch {
            try {
                val info = fileRepository.inspectPdf(uri, password)
                currentPassword = password
                pendingUri = null
                _passwordPrompt.value = null
                _uiState.value = PageNumbersUiState.FileSelected(info)
            } catch (e: AppError.PasswordRequired) {
                pendingUri = uri
                _passwordPrompt.value = PasswordPrompt()
            } catch (e: AppError.WrongPassword) {
                pendingUri = uri
                _passwordPrompt.value = PasswordPrompt(context.getString(R.string.vm_incorrect_password))
            } catch (e: AppError) {
                _uiState.value = PageNumbersUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error inspecting PDF for page numbers")
                _uiState.value = PageNumbersUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun updatePosition(position: PageNumberPosition) {
        _uiState.update { state ->
            if (state is PageNumbersUiState.FileSelected) state.copy(position = position) else state
        }
    }

    fun updateFormat(format: PageNumberFormat) {
        _uiState.update { state ->
            if (state is PageNumbersUiState.FileSelected) state.copy(format = format) else state
        }
    }

    fun updateStartNumber(startNumber: Int) {
        _uiState.update { state ->
            if (state is PageNumbersUiState.FileSelected) state.copy(startNumber = startNumber.coerceAtLeast(1)) else state
        }
    }

    fun startJob(password: String? = currentPassword) {
        val state = _uiState.value as? PageNumbersUiState.FileSelected ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = PageNumbersUiState.Processing(0, context.getString(R.string.vm_adding_page_numbers))
            try {
                val output = pdfJobRunner.runPageNumbersJob(
                    docInfo = state.documentInfo,
                    position = state.position,
                    startNumber = state.startNumber,
                    format = state.format,
                    password = password
                ) { percent, msg ->
                    _uiState.value = PageNumbersUiState.Processing(percent, msg)
                }
                _uiState.value = PageNumbersUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = PageNumbersUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error applying page numbers")
                _uiState.value = PageNumbersUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        activeJob?.cancel()
        _uiState.value = PageNumbersUiState.Idle
    }
}
