package com.adeelit.pdf.feature.merge

import com.adeelit.pdf.R
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.work.PdfJobRunner
import com.adeelit.pdf.domain.model.AppError
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class MergeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<MergeUiState>(MergeUiState.Ready())
    val uiState: StateFlow<MergeUiState> = _uiState.asStateFlow()

    private var mergeJob: Job? = null

    fun addUris(uris: List<Uri>) {
        val state = _uiState.value as? MergeUiState.Ready ?: return
        val currentList = state.selectedUris.toMutableList()
        val currentNames = state.fileNames.toMutableMap()

        for (uri in uris) {
            if (!currentList.contains(uri)) {
                currentList.add(uri)
                currentNames[uri] = getFileName(uri)
            }
        }

        _uiState.value = state.copy(selectedUris = currentList, fileNames = currentNames)
    }

    fun removeUri(uri: Uri) {
        val state = _uiState.value as? MergeUiState.Ready ?: return
        val currentList = state.selectedUris.toMutableList()
        currentList.remove(uri)
        val currentNames = state.fileNames.toMutableMap()
        currentNames.remove(uri)

        _uiState.value = state.copy(selectedUris = currentList, fileNames = currentNames)
    }

    fun moveUriUp(index: Int) {
        val state = _uiState.value as? MergeUiState.Ready ?: return
        if (index <= 0 || index >= state.selectedUris.size) return
        val list = state.selectedUris.toMutableList()
        val item = list.removeAt(index)
        list.add(index - 1, item)
        _uiState.value = state.copy(selectedUris = list)
    }

    fun moveUriDown(index: Int) {
        val state = _uiState.value as? MergeUiState.Ready ?: return
        if (index < 0 || index >= state.selectedUris.size - 1) return
        val list = state.selectedUris.toMutableList()
        val item = list.removeAt(index)
        list.add(index + 1, item)
        _uiState.value = state.copy(selectedUris = list)
    }

    fun startMerge() {
        val state = _uiState.value as? MergeUiState.Ready ?: return
        if (state.selectedUris.size < 2) return

        mergeJob = viewModelScope.launch {
            _uiState.value = MergeUiState.Processing(0, context.getString(R.string.vm_preparing_merge))
            try {
                val output = pdfJobRunner.runMergeJob(state.selectedUris) { percent, msg ->
                    _uiState.value = MergeUiState.Processing(percent, msg)
                }
                _uiState.value = MergeUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = MergeUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error merging PDFs")
                _uiState.value = MergeUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelMerge() {
        mergeJob?.cancel()
        _uiState.value = MergeUiState.Ready()
    }

    private fun getFileName(uri: Uri): String {
        var name = "document.pdf"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    name = cursor.getString(nameIndex) ?: "document.pdf"
                }
            }
        }
        return name
    }
}
