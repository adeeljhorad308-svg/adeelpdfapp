package com.adeelit.pdf.feature.sign

import com.adeelit.pdf.R
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.common.PasswordPrompt
import com.adeelit.pdf.core.security.KeystoreHelper
import com.adeelit.pdf.core.work.PdfJobRunner
import com.adeelit.pdf.data.repository.FileRepository
import com.adeelit.pdf.domain.model.AppError
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject

@HiltViewModel
class SignViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileRepository: FileRepository,
    private val pdfJobRunner: PdfJobRunner
) : ViewModel() {

    private val _uiState = MutableStateFlow<SignUiState>(SignUiState.Idle)
    val uiState: StateFlow<SignUiState> = _uiState.asStateFlow()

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
                val savedSig = loadEncryptedSignature()
                _uiState.value = SignUiState.FileSelected(
                    documentInfo = info,
                    savedSignatureBitmap = savedSig,
                    isDrawingMode = savedSig == null
                )
            } catch (e: AppError.PasswordRequired) {
                pendingUri = uri
                _passwordPrompt.value = PasswordPrompt()
            } catch (e: AppError.WrongPassword) {
                pendingUri = uri
                _passwordPrompt.value = PasswordPrompt(context.getString(R.string.vm_incorrect_password))
            } catch (e: AppError) {
                _uiState.value = SignUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error inspecting PDF for signing")
                _uiState.value = SignUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun saveSignature(bitmap: Bitmap) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    val baos = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
                    val rawBytes = baos.toByteArray()
                    val encryptedBytes = KeystoreHelper.encryptBytes(rawBytes)

                    val sigDir = File(context.filesDir, "signatures").apply { mkdirs() }
                    File(sigDir, "saved_signature.enc").writeBytes(encryptedBytes)
                } catch (e: Exception) {
                    Timber.e(e, "Failed to save encrypted signature")
                }
            }
            _uiState.update { state ->
                if (state is SignUiState.FileSelected) {
                    state.copy(savedSignatureBitmap = bitmap, isDrawingMode = false)
                } else state
            }
        }
    }

    fun setDrawingMode(isDrawing: Boolean) {
        _uiState.update { state ->
            if (state is SignUiState.FileSelected) state.copy(isDrawingMode = isDrawing) else state
        }
    }

    fun updatePosition(normX: Float, normY: Float) {
        _uiState.update { state ->
            if (state is SignUiState.FileSelected) state.copy(normX = normX, normY = normY) else state
        }
    }

    /** Drag and pinch on the page preview; [panX] and [panY] are fractions of the page. */
    fun transformSignature(panX: Float, panY: Float, zoom: Float) {
        _uiState.update { state ->
            if (state is SignUiState.FileSelected) {
                val next = SignPlacement(state.normX, state.normY, state.normWidth).transformed(panX, panY, zoom)
                state.copy(normX = next.x, normY = next.y, normWidth = next.width)
            } else state
        }
    }

    fun updatePage(pageIndex: Int) {
        _uiState.update { state ->
            if (state is SignUiState.FileSelected) state.copy(targetPageIndex = pageIndex) else state
        }
    }

    fun updateRepeatMode(mode: String) {
        _uiState.update { state ->
            if (state is SignUiState.FileSelected) state.copy(repeatMode = mode) else state
        }
    }

    fun startJob(password: String? = currentPassword) {
        val state = _uiState.value as? SignUiState.FileSelected ?: return
        val signature = state.savedSignatureBitmap ?: return
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.value = SignUiState.Processing(0, context.getString(R.string.vm_embedding_signature))
            try {
                val output = pdfJobRunner.runSignJob(
                    docInfo = state.documentInfo,
                    signatureBitmap = signature,
                    targetPageIndex = state.targetPageIndex,
                    normX = state.normX,
                    normY = state.normY,
                    normWidth = state.normWidth,
                    normHeight = 0f,
                    repeatMode = state.repeatMode,
                    password = password
                ) { percent, msg ->
                    _uiState.value = SignUiState.Processing(percent, msg)
                }
                _uiState.value = SignUiState.Success(output)
            } catch (e: AppError) {
                _uiState.value = SignUiState.Error(e)
            } catch (e: Exception) {
                Timber.e(e, "Error signing PDF")
                _uiState.value = SignUiState.Error(AppError.Unknown(e))
            }
        }
    }

    fun cancelJob() {
        activeJob?.cancel()
        _uiState.value = SignUiState.Idle
    }

    private suspend fun loadEncryptedSignature(): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val sigFile = File(context.filesDir, "signatures/saved_signature.enc")
            if (!sigFile.exists()) return@withContext null
            val encrypted = sigFile.readBytes()
            val decrypted = KeystoreHelper.decryptBytes(encrypted)
            if (decrypted.isEmpty()) return@withContext null
            BitmapFactory.decodeByteArray(decrypted, 0, decrypted.size)
        } catch (e: Exception) {
            Timber.e(e, "Failed to decrypt saved signature")
            null
        }
    }
}
