package com.adeelit.pdf.feature.watermark

import com.adeelit.pdf.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.common.PasswordPrompt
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
class WatermarkViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<WatermarkUiState>(WatermarkUiState.Idle)
    val uiState: StateFlow<WatermarkUiState> = _uiState.asStateFlow()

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
                _uiState.value = WatermarkUiState.FileSelected(info)
            } catch (e: AppError.PasswordRequired) {
                pendingUri = uri
                _passwordPrompt.value = PasswordPrompt()
            } catch (e: AppError.WrongPassword) {
                pendingUri = uri
                _passwordPrompt.value = PasswordPrompt(context.getString(R.string.vm_incorrect_password))
            } catch (e: AppError) {
                _uiState.value = WatermarkUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error inspecting PDF for watermark")
                _uiState.value = WatermarkUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun updateText(text: String) {
        _uiState.update { state ->
            if (state is WatermarkUiState.FileSelected) state.copy(text = text) else state
        }
    }

    fun updateFontSize(size: Float) {
        _uiState.update { state ->
            if (state is WatermarkUiState.FileSelected) state.copy(fontSize = size) else state
        }
    }

    fun updateOpacity(opacity: Float) {
        _uiState.update { state ->
            if (state is WatermarkUiState.FileSelected) state.copy(opacity = opacity) else state
        }
    }

    fun updateRotation(angle: Float) {
        _uiState.update { state ->
            if (state is WatermarkUiState.FileSelected) state.copy(rotationAngleDegrees = angle) else state
        }
    }

    fun startJob(password: String? = currentPassword) {
        val state = _uiState.value as? WatermarkUiState.FileSelected ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = WatermarkUiState.Processing(0, context.getString(R.string.vm_adding_watermark))
            try {
                val output = pdfJobRunner.runWatermarkJob(
                    docInfo = state.documentInfo,
                    text = state.text,
                    fontSize = state.fontSize,
                    opacity = state.opacity,
                    rotationAngleDegrees = state.rotationAngleDegrees,
                    password = password
                ) { percent, msg ->
                    _uiState.value = WatermarkUiState.Processing(percent, msg)
                }
                _uiState.value = WatermarkUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = WatermarkUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error applying watermark")
                _uiState.value = WatermarkUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        activeJob?.cancel()
        _uiState.value = WatermarkUiState.Idle
    }
}
