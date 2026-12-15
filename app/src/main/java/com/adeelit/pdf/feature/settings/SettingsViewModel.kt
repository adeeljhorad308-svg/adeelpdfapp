package com.adeelit.pdf.feature.settings

import android.app.Application
import androidx.biometric.BiometricManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.core.backup.GoogleDriveBackupManager
import com.adeelit.pdf.core.work.SyncWorker
import com.adeelit.pdf.data.repository.AppTheme
import com.adeelit.pdf.core.scan.ScanFilter
import com.adeelit.pdf.core.scan.ScanQuality
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.model.UserProfile
import com.adeelit.pdf.domain.repository.AuthRepository
import com.adeelit.pdf.domain.repository.CloudSyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import android.net.Uri
import com.adeelit.pdf.core.backup.LocalBackupManager
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val preferencesRepository: UserPreferencesRepository,
    private val googleDriveBackupManager: GoogleDriveBackupManager,
    private val localBackupManager: LocalBackupManager,
    private val authRepository: AuthRepository,
    private val cloudSyncRepository: CloudSyncRepository
) : AndroidViewModel(application) {

    private var pendingRestoreUri: Uri? = null

    private val _localUiState = MutableStateFlow(SettingsUiState())

    private val isBackupRunningFlow = WorkManager.getInstance(application)
        .getWorkInfosForUniqueWorkFlow(SyncWorker.WORK_NAME)
        .map { infos ->
            // A job waiting for its first run, or running now. A job in retry backoff is a failed
            // attempt, so the status line shows "Backup failed" instead of spinning forever.
            infos.any { it.state == WorkInfo.State.RUNNING || (it.state == WorkInfo.State.ENQUEUED && it.runAttemptCount == 0) }
        }

    val uiState: StateFlow<SettingsUiState> = combine(
        _localUiState,
        preferencesRepository.appTheme,
        preferencesRepository.appLanguage,
        preferencesRepository.appLockEnabled,
        authRepository.currentUser,
        preferencesRepository.lastSuccessfulSyncAt,
        preferencesRepository.lastSyncFailed,
        preferencesRepository.notifyOnComplete,
        isBackupRunningFlow
    ) { flows: Array<Any?> ->
        val localState = flows[0] as SettingsUiState
        val theme = flows[1] as AppTheme
        val language = flows[2] as String
        val appLock = flows[3] as Boolean
        val userProfile = flows[4] as? UserProfile
        val lastSyncAt = flows[5] as Long
        val syncFailed = flows[6] as Boolean
        val notifyOnComplete = flows[7] as Boolean
        val backupRunning = flows[8] as Boolean

        val profile = userProfile ?: UserProfile(uid = "GUEST", displayName = "Guest User", email = null, photoUrl = null, isGuest = true)
        val backupText = when {
            profile.isGuest || profile.email.isNullOrEmpty() -> "Local mode · Files stay on phone"
            syncFailed -> "Backup failed · Retry"
            lastSyncAt > 0L -> {
                val elapsed = System.currentTimeMillis() - lastSyncAt
                when {
                    elapsed < 60_000L -> "Backed up · Just now"
                    elapsed < 3600_000L -> "Backed up · ${elapsed / 60_000L}m ago"
                    elapsed < 86400_000L -> "Backed up · ${elapsed / 3600_000L}h ago"
                    else -> "Backed up · ${java.text.SimpleDateFormat("d MMM", java.util.Locale.US).format(java.util.Date(lastSyncAt))}"
                }
            }
            else -> "Not backed up yet"
        }

        localState.copy(
            currentTheme = theme,
            currentLanguage = language,
            appLockEnabled = appLock,
            userProfile = profile,
            notificationsEnabled = notifyOnComplete,
            isBackupRunning = backupRunning,
            backupStatusText = if (backupRunning && !profile.isGuest) "Backing up…" else backupText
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

    /** Starts a real backup of the file list now. The status line follows the actual WorkManager job. */
    fun performCloudSync() {
        if (uiState.value.userProfile.isGuest) {
            _localUiState.update { it.copy(userMessage = "Sign in with your university account to back up.") }
            return
        }
        SyncWorker.enqueueSync(getApplication(), replace = true)
    }

    val scannerSettings: StateFlow<ScannerSettings> = combine(
        preferencesRepository.scanAutoCapture,
        preferencesRepository.scanQuality,
        preferencesRepository.scanDefaultFilter
    ) { auto, quality, filter ->
        ScannerSettings(
            autoCapture = auto,
            quality = ScanQuality.fromName(quality),
            filter = runCatching { ScanFilter.valueOf(filter) }.getOrDefault(ScanFilter.ENHANCED)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ScannerSettings())

    fun setScanAutoCapture(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setScanAutoCapture(enabled) }
    }

    fun setScanQuality(quality: ScanQuality) {
        viewModelScope.launch { preferencesRepository.setScanQuality(quality.name) }
    }

    fun setScanFilter(filter: ScanFilter) {
        viewModelScope.launch { preferencesRepository.setScanDefaultFilter(filter.name) }
    }
    fun setNotifyOnComplete(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotifyOnComplete(enabled) }
    }

    fun showMessage(message: String) {
        _localUiState.update { it.copy(userMessage = message) }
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

    fun exportLocalBackup(uri: Uri) {
        viewModelScope.launch {
            val result = localBackupManager.exportBackup(uri)
            result.fold(
                onSuccess = {
                    _localUiState.update { it.copy(userMessage = "Backup file saved.") }
                },
                onFailure = { error ->
                    _localUiState.update { it.copy(userMessage = "Could not save the backup file.") }
                }
            )
        }
    }

    fun confirmAndRestoreLocalBackup(uri: Uri) {
        pendingRestoreUri = uri
        _localUiState.update { it.copy(showRestoreConfirmDialog = true) }
    }

    fun dismissRestoreDialog() {
        pendingRestoreUri = null
        _localUiState.update { it.copy(showRestoreConfirmDialog = false) }
    }

    fun performRestore() {
        val uri = pendingRestoreUri ?: return
        viewModelScope.launch {
            _localUiState.update { it.copy(showRestoreConfirmDialog = false) }
            val result = localBackupManager.validateAndRestoreBackup(uri)
            result.fold(
                onSuccess = {
                    _localUiState.update { it.copy(userMessage = "Backup file imported. Your history is updated.") }
                },
                onFailure = { error ->
                    _localUiState.update { it.copy(userMessage = "This file is not a valid Adeel PDF backup.") }
                }
            )
        }
    }
}

/** Scanner choices shown in Settings. */
data class ScannerSettings(
    val autoCapture: Boolean = true,
    val quality: ScanQuality = ScanQuality.BALANCED,
    val filter: ScanFilter = ScanFilter.ENHANCED
)
