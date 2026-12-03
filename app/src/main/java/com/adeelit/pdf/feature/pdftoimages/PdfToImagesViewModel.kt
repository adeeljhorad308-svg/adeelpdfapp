package com.adeelit.pdf.feature.pdftoimages

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<PdfToImagesUiState>(PdfToImagesUiState.Idle)
    val uiState: StateFlow<PdfToImagesUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun selectFile(uri: Uri, password: String? = null) {
        viewModelScope.launch {
            try {
                val info = fileRepository.inspectPdf(uri, password)
                _uiState.value = PdfToImagesUiState.FileSelected(info)
            } catch (e: AppError) {
                _uiState.value = PdfToImagesUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error inspecting PDF for conversion")
                _uiState.value = PdfToImagesUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun startConversion(password: String? = null) {
        val state = _uiState.value as? PdfToImagesUiState.FileSelected ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = PdfToImagesUiState.Processing(0, "Exporting pages as images...")
            try {
                val output = pdfJobRunner.runPdfToImagesJob(
                    docInfo = state.documentInfo,
                    password = password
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
