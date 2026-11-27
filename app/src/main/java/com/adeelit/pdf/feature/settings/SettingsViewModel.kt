package com.adeelit.pdf.feature.settings

import android.app.Application
import androidx.biometric.BiometricManager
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

    init {
        loadCacheSize()
    }

    private fun loadCacheSize() {
        viewModelScope.launch {
            try {
                val context = getApplication<Application>()
                val sizeBytes = calculateCacheSize(context.cacheDir)
                val mb = sizeBytes / (1024.0 * 1024.0)
                val sizeText = String.format(java.util.Locale.US, "%.1f MB temporary files", mb)
                _localUiState.update { it.copy(cacheSizeText = sizeText) }
            } catch (e: Exception) {
                _localUiState.update { it.copy(cacheSizeText = "0.0 MB temporary files") }
            }
        }
    }

    private fun calculateCacheSize(dir: File): Long {
        var length: Long = 0
        dir.listFiles()?.forEach { file ->
            length += if (file.isDirectory) calculateCacheSize(file) else file.length()
        }
        return length
    }

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            preferencesRepository.setAppTheme(theme)
            _localUiState.update { it.copy(showThemeDialog = false) }
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                val context = getApplication<Application>()
                val biometricManager = BiometricManager.from(context)
                val canAuth = biometricManager.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
                    _localUiState.update { it.copy(userMessage = "Set a screen lock first in device settings.") }
                    return@launch
                }
            }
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

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _localUiState.update {
                it.copy(
                    showSignOutDialog = false,
                    showAccountDetailsDialog = false,
                    syncStatus = SyncStatus.Idle,
                    backupStatusText = "Not backed up yet",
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
                            backupStatusText = "Not backed up yet",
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
            _localUiState.update { it.copy(syncStatus = SyncStatus.Syncing, backupStatusText = "Backing up…") }
            val result = cloudSyncRepository.performFullSync()
            result.fold(
                onSuccess = { msg ->
                    _localUiState.update {
                        it.copy(
                            syncStatus = SyncStatus.Success(msg),
                            backupStatusText = "Backed up · Just now",
                            lastSyncTimeText = msg,
                            userMessage = "Cloud Sync Complete!"
                        )
                    }
                },
                onFailure = { error ->
                    _localUiState.update {
                        it.copy(
                            syncStatus = SyncStatus.Error(error.localizedMessage ?: "Cloud sync failed"),
                            backupStatusText = "Backup failed · Retry",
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
                loadCacheSize()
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
