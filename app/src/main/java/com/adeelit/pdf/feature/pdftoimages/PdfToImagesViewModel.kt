package com.adeelit.pdf.feature.pdftoimages

import com.adeelit.pdf.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.common.PasswordPrompt
import com.adeelit.pdf.core.pdf.PageSelection
import com.adeelit.pdf.core.work.PdfJobRunner
import com.adeelit.pdf.data.repository.FileRepository
import com.adeelit.pdf.domain.model.AppError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class PdfToImagesViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<PdfToImagesUiState>(PdfToImagesUiState.Idle)
    val uiState: StateFlow<PdfToImagesUiState> = _uiState.asStateFlow()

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
                _uiState.value = PdfToImagesUiState.FileSelected(
                    documentInfo = info,
                    selectedPages = PageSelection.all(info.pageCount)
                )
            } catch (e: AppError.PasswordRequired) {
                pendingUri = uri
                _passwordPrompt.value = PasswordPrompt()
            } catch (e: AppError.WrongPassword) {
                pendingUri = uri
                _passwordPrompt.value = PasswordPrompt(context.getString(R.string.vm_incorrect_password))
            } catch (e: AppError) {
                _uiState.value = PdfToImagesUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error inspecting PDF for conversion")
                _uiState.value = PdfToImagesUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun togglePage(index: Int) {
        val state = _uiState.value as? PdfToImagesUiState.FileSelected ?: return
        _uiState.value = state.copy(selectedPages = PageSelection.toggle(state.selectedPages, index))
    }

    fun setSelectedPages(pages: Set<Int>) {
        val state = _uiState.value as? PdfToImagesUiState.FileSelected ?: return
        _uiState.value = state.copy(selectedPages = pages)
    }

    fun setQuality(quality: ImageQuality) {
        val state = _uiState.value as? PdfToImagesUiState.FileSelected ?: return
        _uiState.value = state.copy(quality = quality)
    }

    fun startConversion(password: String? = currentPassword) {
        val state = _uiState.value as? PdfToImagesUiState.FileSelected ?: return
        if (state.selectedPages.isEmpty()) return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = PdfToImagesUiState.Processing(0, context.getString(R.string.vm_exporting_images))
            try {
                val output = pdfJobRunner.runPdfToImagesJob(
                    docInfo = state.documentInfo,
                    password = password,
                    selectedPages = state.selectedPages,
                    quality = state.quality.jpegQuality
                ) { percent, msg ->
                    _uiState.value = PdfToImagesUiState.Processing(percent, msg)
                }
                _uiState.value = PdfToImagesUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = PdfToImagesUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error converting PDF to images")
                _uiState.value = PdfToImagesUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        activeJob?.cancel()
        _uiState.value = PdfToImagesUiState.Idle
    }
}
