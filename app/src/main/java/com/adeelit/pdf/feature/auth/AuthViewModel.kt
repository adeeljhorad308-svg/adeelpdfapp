package com.adeelit.pdf.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun signIn(email: String, pass: String) {
        if (!email.lowercase().endsWith("@student.uol.edu.pk")) {
            _uiState.value = AuthUiState.Error("Please use your university account (@student.uol.edu.pk)")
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
        if (!email.lowercase().endsWith("@student.uol.edu.pk")) {
            _uiState.value = AuthUiState.Error("Please use your university account (@student.uol.edu.pk)")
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
        if (email.isBlank() || !email.lowercase().endsWith("@student.uol.edu.pk")) {
            _uiState.value = AuthUiState.Error("Please enter a valid university email (@student.uol.edu.pk)")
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

    fun handleGoogleIdToken(idToken: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = authRepository.signInWithGoogleCredential(idToken)
            result.fold(
                onSuccess = { _uiState.value = AuthUiState.Success },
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
