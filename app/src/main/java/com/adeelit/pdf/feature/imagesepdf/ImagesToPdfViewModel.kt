package com.adeelit.pdf.feature.imagesepdf

import com.adeelit.pdf.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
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
    @ApplicationContext private val context: Context,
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
        _uiState.value = state.copy(
            selectedUris = currentList,
            picked = state.picked?.takeIf { it != uri }
        )
    }

    /** Picks a picture to move or remove; tapping the picked one again lets go of it. */
    fun togglePicked(uri: Uri) {
        val state = _uiState.value as? ImagesToPdfUiState.Ready ?: return
        _uiState.value = state.copy(picked = if (state.picked == uri) null else uri)
    }

    fun movePickedEarlier() {
        val state = _uiState.value as? ImagesToPdfUiState.Ready ?: return
        val picked = state.picked ?: return
        _uiState.value = state.copy(selectedUris = ImageListOps.moveEarlier(state.selectedUris, picked))
    }

    fun movePickedLater() {
        val state = _uiState.value as? ImagesToPdfUiState.Ready ?: return
        val picked = state.picked ?: return
        _uiState.value = state.copy(selectedUris = ImageListOps.moveLater(state.selectedUris, picked))
    }

    fun removePicked() {
        val state = _uiState.value as? ImagesToPdfUiState.Ready ?: return
        state.picked?.let { removeUri(it) }
    }

    fun startConversion() {
        val state = _uiState.value as? ImagesToPdfUiState.Ready ?: return
        if (state.selectedUris.isEmpty()) return

        conversionJob = viewModelScope.launch {
            _uiState.value = ImagesToPdfUiState.Processing(0, context.getString(R.string.vm_converting_images))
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
