package com.adeelit.pdf.feature.imagesepdf

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.work.PdfJobRunner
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
class ImagesToPdfViewModel @Inject constructor(
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<ImagesToPdfUiState>(ImagesToPdfUiState.Ready())
    val uiState: StateFlow<ImagesToPdfUiState> = _uiState.asStateFlow()

    private var conversionJob: Job? = null

    fun addUris(uris: List<Uri>) {
        val state = _uiState.value as? ImagesToPdfUiState.Ready ?: return
        val currentList = state.selectedUris.toMutableList()
        for (uri in uris) {
            if (!currentList.contains(uri)) {
                currentList.add(uri)
            }
        }
        _uiState.value = state.copy(selectedUris = currentList)
    }

    fun removeUri(uri: Uri) {
        val state = _uiState.value as? ImagesToPdfUiState.Ready ?: return
        val currentList = state.selectedUris.toMutableList()
        currentList.remove(uri)
        _uiState.value = state.copy(selectedUris = currentList)
    }

    fun startConversion() {
        val state = _uiState.value as? ImagesToPdfUiState.Ready ?: return
        if (state.selectedUris.isEmpty()) return

        conversionJob = viewModelScope.launch {
            _uiState.value = ImagesToPdfUiState.Processing(0, "Converting images to PDF...")
            try {
                val output = pdfJobRunner.runImagesToPdfJob(state.selectedUris) { percent, msg ->
                    _uiState.value = ImagesToPdfUiState.Processing(percent, msg)
                }
                _uiState.value = ImagesToPdfUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = ImagesToPdfUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error converting images to PDF")
                _uiState.value = ImagesToPdfUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        conversionJob?.cancel()
        _uiState.value = ImagesToPdfUiState.Ready()
    }
}
