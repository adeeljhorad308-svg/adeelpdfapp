package com.adeelit.pdf.feature.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.R
import com.adeelit.pdf.data.repository.GoogleAuthClient
import com.adeelit.pdf.data.repository.AuthRepositoryImpl
import com.adeelit.pdf.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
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
    private val authRepository: AuthRepository,
    private val googleAuthClient: GoogleAuthClient
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                val serverClientId = context.getString(R.string.default_web_client_id)
                val credential = googleAuthClient.signIn(serverClientId)
                val email = credential.id
                if (!email.lowercase().endsWith("@${AuthRepositoryImpl.ALLOWED_EMAIL_DOMAIN}")) {
                    _uiState.value = AuthUiState.Error("Please use your university account (@${AuthRepositoryImpl.ALLOWED_EMAIL_DOMAIN})")
                    return@launch
                }
                val repo = authRepository as? AuthRepositoryImpl
                if (repo != null) {
                    val result = repo.signInWithGoogleCredential(credential)
                    result.fold(
                        onSuccess = { _uiState.value = AuthUiState.Success },
                        onFailure = { err -> _uiState.value = AuthUiState.Error(UserMessageMapper.map(err)) }
                    )
                } else {
                    _uiState.value = AuthUiState.Error("Authentication error")
                }
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.localizedMessage ?: "Google Sign-In failed")
            }
        }
    }

    fun signIn(email: String, pass: String) {
        if (!email.lowercase().endsWith("@${AuthRepositoryImpl.ALLOWED_EMAIL_DOMAIN}")) {
            _uiState.value = AuthUiState.Error("Please use your university account (@${AuthRepositoryImpl.ALLOWED_EMAIL_DOMAIN})")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = authRepository.signInWithEmail(email, pass)
            result.fold(
                onSuccess = { _uiState.value = AuthUiState.Success },
                onFailure = { err ->
                    _uiState.value = AuthUiState.Error(UserMessageMapper.map(err))
                }
            )
        }
    }

    fun signUp(name: String, email: String, pass: String) {
        if (!email.lowercase().endsWith("@${AuthRepositoryImpl.ALLOWED_EMAIL_DOMAIN}")) {
            _uiState.value = AuthUiState.Error("Please use your university account (@${AuthRepositoryImpl.ALLOWED_EMAIL_DOMAIN})")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = authRepository.signUpWithEmail(name, email, pass)
            result.fold(
                onSuccess = { _uiState.value = AuthUiState.VerificationSent },
                onFailure = { err ->
                    _uiState.value = AuthUiState.Error(UserMessageMapper.map(err))
                }
            )
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank() || !email.lowercase().endsWith("@${AuthRepositoryImpl.ALLOWED_EMAIL_DOMAIN}")) {
            _uiState.value = AuthUiState.Error("Please enter a valid university email (@${AuthRepositoryImpl.ALLOWED_EMAIL_DOMAIN})")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = authRepository.sendPasswordResetEmail(email)
            result.fold(
                onSuccess = { _uiState.value = AuthUiState.VerificationSent },
                onFailure = { err ->
                    _uiState.value = AuthUiState.Error(UserMessageMapper.map(err))
                }
            )
        }
    }

    fun resetState() {
        _uiState.value = AuthUiState.Idle
    }
}
