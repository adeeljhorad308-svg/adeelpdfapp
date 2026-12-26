package com.adeelit.pdf.feature.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.R
import com.adeelit.pdf.core.common.UserMessageMapper
import com.adeelit.pdf.core.work.SyncWorker
import com.adeelit.pdf.data.repository.AllowedDomainsProvider
import com.adeelit.pdf.data.repository.AuthRepositoryImpl
import com.adeelit.pdf.data.repository.GoogleAuthClient
import com.adeelit.pdf.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class Error(val message: String) : AuthUiState
    data object Success : AuthUiState
    data object VerificationSent : AuthUiState
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authRepository: AuthRepository,
    private val googleAuthClient: GoogleAuthClient,
    private val allowedDomainsProvider: AllowedDomainsProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun signInWithGoogle(ctx: Context) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val serverClientId = ctx.getString(R.string.default_web_client_id)
                val credential = googleAuthClient.signIn(serverClientId)
                val email = credential.id
                val isAllowed = allowedDomainsProvider.isEmailAllowed(email)
                if (!isAllowed) {
                    _uiState.value = AuthUiState.Error(context.getString(R.string.vm_use_university_email))
                    return@launch
                }
                val repo = authRepository as? AuthRepositoryImpl
                if (repo != null) {
                    val result = repo.signInWithGoogleCredential(credential)
                    result.fold(
                        onSuccess = {
                            SyncWorker.enqueueSync(context)
                            _uiState.value = AuthUiState.Success
                        },
                        onFailure = { err -> _uiState.value = AuthUiState.Error(UserMessageMapper.getFriendlyMessage(err)) }
                    )
                } else {
                    _uiState.value = AuthUiState.Error(context.getString(R.string.vm_auth_error))
                }
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(UserMessageMapper.getFriendlyMessage(e))
            }
        }
    }

    fun signIn(email: String, pass: String) {
        if (!AllowedDomainsProvider.isDomainAllowed(email)) {
            _uiState.value = AuthUiState.Error(context.getString(R.string.vm_use_university_email))
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = authRepository.signInWithEmail(email, pass)
            result.fold(
                onSuccess = {
                    SyncWorker.enqueueSync(context)
                    _uiState.value = AuthUiState.Success
                },
                onFailure = { err ->
                    val msg = err.message ?: ""
                    if (msg.contains("EMAIL_NOT_VERIFIED", ignoreCase = true)) {
                        _uiState.value = AuthUiState.VerificationSent
                    } else {
                        _uiState.value = AuthUiState.Error(UserMessageMapper.getFriendlyMessage(err))
                    }
                }
            )
        }
    }

    fun signUp(name: String, email: String, pass: String) {
        if (!AllowedDomainsProvider.isDomainAllowed(email)) {
            _uiState.value = AuthUiState.Error(context.getString(R.string.vm_use_university_email))
            return
        }
        if (pass.length < 8) {
            _uiState.value = AuthUiState.Error(context.getString(R.string.vm_password_min_8))
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = authRepository.signUpWithEmail(name, email, pass)
            result.fold(
                onSuccess = { _uiState.value = AuthUiState.VerificationSent },
                onFailure = { err ->
                    _uiState.value = AuthUiState.Error(UserMessageMapper.getFriendlyMessage(err))
                }
            )
        }
    }

    fun checkEmailVerification() {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val repo = authRepository as? AuthRepositoryImpl
            if (repo != null) {
                val result = repo.checkEmailVerified()
                result.fold(
                    onSuccess = {
                        SyncWorker.enqueueSync(context)
                        _uiState.value = AuthUiState.Success
                    },
                    onFailure = { err ->
                        _uiState.value = AuthUiState.Error(UserMessageMapper.getFriendlyMessage(err))
                    }
                )
            } else {
                _uiState.value = AuthUiState.Error(context.getString(R.string.vm_auth_error))
            }
        }
    }

    fun resendVerificationEmail(onSent: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val repo = authRepository as? AuthRepositoryImpl
            if (repo != null) {
                val result = repo.resendVerificationEmail()
                result.fold(
                    onSuccess = {
                        _uiState.value = AuthUiState.VerificationSent
                        onSent()
                    },
                    onFailure = { err ->
                        _uiState.value = AuthUiState.Error(UserMessageMapper.getFriendlyMessage(err))
                    }
                )
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (!AllowedDomainsProvider.isDomainAllowed(email)) {
            _uiState.value = AuthUiState.Error(context.getString(R.string.vm_use_university_email))
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = authRepository.sendPasswordResetEmail(email)
            result.fold(
                onSuccess = { _uiState.value = AuthUiState.VerificationSent },
                onFailure = { err ->
                    _uiState.value = AuthUiState.Error(UserMessageMapper.getFriendlyMessage(err))
                }
            )
        }
    }

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }
}
