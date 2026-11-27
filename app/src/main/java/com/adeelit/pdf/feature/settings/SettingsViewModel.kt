package com.adeelit.pdf.feature.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.backup.GoogleDriveBackupManager
import com.adeelit.pdf.data.repository.AppTheme
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.model.UserProfile
import com.adeelit.pdf.domain.repository.AuthRepository
import com.adeelit.pdf.domain.repository.CloudSyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val preferencesRepository: UserPreferencesRepository,
    private val googleDriveBackupManager: GoogleDriveBackupManager,
    private val authRepository: AuthRepository,
    private val cloudSyncRepository: CloudSyncRepository
) : AndroidViewModel(application) {

    private val _localUiState = MutableStateFlow(SettingsUiState())

    val uiState: StateFlow<SettingsUiState> = combine(
        _localUiState,
        preferencesRepository.appTheme,
        preferencesRepository.appLanguage,
        preferencesRepository.appLockEnabled,
        authRepository.currentUser
    ) { localState, theme, language, appLock, userProfile ->
        localState.copy(
            currentTheme = theme,
            currentLanguage = language,
            appLockEnabled = appLock,
            userProfile = userProfile ?: UserProfile(uid = "GUEST", displayName = "Guest User", email = null, photoUrl = null, isGuest = true)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            preferencesRepository.setAppTheme(theme)
            _localUiState.update { it.copy(showThemeDialog = false) }
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAppLockEnabled(enabled)
        }
    }

    fun showThemeDialog() {
        _localUiState.update { it.copy(showThemeDialog = true) }
    }

    fun dismissThemeDialog() {
        _localUiState.update { it.copy(showThemeDialog = false) }
    }

    fun showSignOutDialog() {
        _localUiState.update { it.copy(showSignOutDialog = true) }
    }

    fun dismissSignOutDialog() {
        _localUiState.update { it.copy(showSignOutDialog = false) }
    }

    fun showDeleteAccountDialog() {
        _localUiState.update { it.copy(showDeleteAccountDialog = true) }
    }

    fun dismissDeleteAccountDialog() {
        _localUiState.update { it.copy(showDeleteAccountDialog = false) }
    }

    fun showAccountDetailsDialog() {
        _localUiState.update { it.copy(showAccountDetailsDialog = true) }
    }

    fun dismissAccountDetailsDialog() {
        _localUiState.update { it.copy(showAccountDetailsDialog = false) }
    }

    fun handleGoogleSignInToken(idToken: String) {
        viewModelScope.launch {
            _localUiState.update { it.copy(syncStatus = SyncStatus.Syncing) }
            val result = authRepository.signInWithGoogleCredential(idToken)
            result.fold(
                onSuccess = { profile ->
                    _localUiState.update {
                        it.copy(
                            syncStatus = SyncStatus.Success("Signed in as ${profile.displayName}"),
                            userMessage = "Successfully signed in with Google!"
                        )
                    }
                    performCloudSync()
                },
                onFailure = { error ->
                    _localUiState.update {
                        it.copy(
                            syncStatus = SyncStatus.Error(error.localizedMessage ?: "Google Sign-In failed"),
                            userMessage = "Sign-In Failed: ${error.localizedMessage}"
                        )
                    }
                }
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _localUiState.update {
                it.copy(
                    showSignOutDialog = false,
                    showAccountDetailsDialog = false,
                    syncStatus = SyncStatus.Idle,
                    userMessage = "Signed out of University Account"
                )
            }
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            val result = authRepository.deleteAccount()
            result.fold(
                onSuccess = {
                    _localUiState.update {
                        it.copy(
                            showDeleteAccountDialog = false,
                            showAccountDetailsDialog = false,
                            userMessage = "Account deleted successfully"
                        )
                    }
                },
                onFailure = { error ->
                    _localUiState.update {
                        it.copy(
                            showDeleteAccountDialog = false,
                            userMessage = "Failed to delete account: ${error.localizedMessage}"
                        )
                    }
                }
            )
        }
    }

    fun performCloudSync() {
        viewModelScope.launch {
            _localUiState.update { it.copy(syncStatus = SyncStatus.Syncing) }
            val result = cloudSyncRepository.performFullSync()
            result.fold(
                onSuccess = { msg ->
                    _localUiState.update {
                        it.copy(
                            syncStatus = SyncStatus.Success(msg),
                            lastSyncTimeText = msg,
                            userMessage = "Cloud Sync Complete!"
                        )
                    }
                },
                onFailure = { error ->
                    _localUiState.update {
                        it.copy(
                            syncStatus = SyncStatus.Error(error.localizedMessage ?: "Cloud sync failed"),
                            userMessage = error.localizedMessage ?: "Cloud sync failed"
                        )
                    }
                }
            )
        }
    }

    fun showClearCacheDialog() {
        _localUiState.update { it.copy(showClearCacheDialog = true) }
    }

    fun dismissClearCacheDialog() {
        _localUiState.update { it.copy(showClearCacheDialog = false) }
    }

    fun clearCache() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            try {
                val workDir = File(context.cacheDir, "work")
                if (workDir.exists()) {
                    workDir.deleteRecursively()
                }
                _localUiState.update {
                    it.copy(
                        showClearCacheDialog = false,
                        userMessage = "Cache cleared successfully"
                    )
                }
            } catch (e: Exception) {
                _localUiState.update {
                    it.copy(
                        showClearCacheDialog = false,
                        userMessage = "Failed to clear cache"
                    )
                }
            }
        }
    }

    fun clearUserMessage() {
        _localUiState.update { it.copy(userMessage = null) }
    }
}
