package com.adeelit.pdf

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.work.SyncWorker
import com.adeelit.pdf.data.repository.AppTheme
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.model.UserProfile
import com.adeelit.pdf.domain.repository.AuthRepository
import com.adeelit.pdf.domain.repository.CloudSyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository,
    private val cloudSyncRepository: CloudSyncRepository
) : ViewModel() {

    val appTheme: StateFlow<AppTheme> = preferencesRepository.appTheme.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppTheme.SYSTEM
    )

    val appLockEnabled: StateFlow<Boolean> = preferencesRepository.appLockEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val onboardingDone: StateFlow<Boolean?> = preferencesRepository.onboardingDone
        .map<Boolean, Boolean?> { it }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val currentUser: StateFlow<UserProfile?> = authRepository.currentUser.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val _appLocked = MutableStateFlow(false)
    val appLocked: StateFlow<Boolean> = _appLocked.asStateFlow()

    init {
        viewModelScope.launch {
            if (authRepository.currentUser.value == null) {
                authRepository.signInAnonymously()
            }

            // Catch up with the cloud backup every time the app opens (signed-in accounts only).
            // A run with nothing to do costs almost nothing, so no timer is needed.
            val user = authRepository.currentUser.value
            if (user != null && !user.isGuest) {
                try {
                    SyncWorker.enqueueSync(context)
                } catch (_: Exception) {}
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingDone(true)
        }
    }

    fun setAppLocked(locked: Boolean) {
        _appLocked.value = locked
    }

    fun onAuthenticationSucceeded() {
        _appLocked.value = false
    }

    fun onAuthenticationFailedOrCancelled() {
        _appLocked.value = true
    }

    fun checkBackgroundTimeout(backgroundTimestamp: Long) {
        val elapsed = System.currentTimeMillis() - backgroundTimestamp
        if (backgroundTimestamp > 0 && elapsed >= 60_000) {
            val appLock = appLockEnabled.value
            val onboarding = onboardingDone.value == true
            if (appLock && onboarding) {
                _appLocked.value = true
            }
        }
    }
}
