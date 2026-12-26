package com.adeelit.pdf.feature.compress

import com.adeelit.pdf.R
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.pdf.params.CompressionLevel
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

sealed interface CompressUiEvent {
    data class ShowToast(val message: String) : CompressUiEvent
}

@HiltViewModel
class CompressViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<CompressUiState>(CompressUiState.Empty)
    val uiState: StateFlow<CompressUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<CompressUiEvent>(Channel.BUFFERED)
    val uiEvent = _uiEvent.receiveAsFlow()

    private var currentUri: Uri? = null
    private var currentPassword: String? = null
    private var compressJob: Job? = null
    private var analysisJob: Job? = null

    fun loadPdf(uri: Uri, password: String? = null) {
        currentUri = uri
        if (password != null) {
            currentPassword = password
        }

        viewModelScope.launch {
            _uiState.value = CompressUiState.LoadingFile(uri.toString())
            try {
                val docInfo = fileRepository.inspectPdf(uri, password ?: currentPassword)
                _uiState.value = CompressUiState.Ready(
                    documentInfo = docInfo,
                    isPasswordRequired = false,
                    passwordError = null
                )
                analyze(uri, docInfo)
            } catch (e: AppError.PasswordRequired) {
                _uiState.value = CompressUiState.Ready(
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
                val currentReady = _uiState.value as? CompressUiState.Ready
                if (currentReady != null) {
                    _uiState.value = currentReady.copy(
                        isPasswordRequired = true,
                        passwordError = context.getString(R.string.vm_incorrect_password)
                    )
                }
            } catch (e: AppError) {
                _uiState.value = CompressUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error loading PDF for compression")
                _uiState.value = CompressUiState.Error(AppError.Unknown(e))
            }
        }
    }

    private fun analyze(uri: Uri, docInfo: com.adeelit.pdf.domain.model.PdfDocumentInfo) {
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            val result = try {
                pdfJobRunner.analyzeCompress(docInfo, currentPassword)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Could not analyse PDF for compression")
                null
            }
            _uiState.update { state ->
                if (state is CompressUiState.Ready && state.documentInfo.uri == uri) {
                    // Start on the mildest level that really saves something, instead of one that does nothing.
                    val size = state.documentInfo.fileSize
                    val useful = result != null && size > 0 && result.estimatedSize[state.level]?.let { it >= size * 0.97 } == true
                    val better = if (useful) {
                        listOf(CompressionLevel.RECOMMENDED, CompressionLevel.STRONG).firstOrNull { (result?.estimatedSize?.get(it) ?: size) < size * 0.9 }
                    } else null
                    state.copy(analysis = result, analysisFailed = result == null, level = better ?: state.level)
                } else state
            }
        }
    }

    fun setLevel(level: CompressionLevel) {
        _uiState.update { state ->
            if (state is CompressUiState.Ready) state.copy(level = level) else state
        }
    }

    fun submitPassword(password: String) {
        currentUri?.let { uri ->
            loadPdf(uri, password)
        }
    }

    fun startCompression() {
        val currentState = _uiState.value as? CompressUiState.Ready ?: return
        val docInfo = currentState.documentInfo

        compressJob = viewModelScope.launch {
            _uiState.value = CompressUiState.Processing(0, context.getString(R.string.vm_preparing_compression))
            try {
                val output = pdfJobRunner.runCompressJob(
                    docInfo = docInfo,
                    level = currentState.level,
                    password = currentPassword
                ) { percent, msg ->
                    _uiState.value = CompressUiState.Processing(percent, msg)
                }
                _uiState.value = CompressUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = CompressUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error executing compression job")
                _uiState.value = CompressUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        compressJob?.cancel()
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = CompressUiState.Empty
        }
    }

    fun clearSelectedFile() {
        currentUri = null
        currentPassword = null
        _uiState.value = CompressUiState.Empty
    }

    fun retryAfterError() {
        currentUri?.let { uri ->
            loadPdf(uri, currentPassword)
        } ?: run {
            _uiState.value = CompressUiState.Empty
        }
    }
}
