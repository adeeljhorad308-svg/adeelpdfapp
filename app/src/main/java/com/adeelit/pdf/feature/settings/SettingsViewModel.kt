package com.adeelit.pdf.feature.settings

import com.adeelit.pdf.R
import android.app.Application
import androidx.biometric.BiometricManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.adeelit.pdf.core.scan.ScanFilter
import com.adeelit.pdf.core.scan.ScanQuality
import com.adeelit.pdf.core.work.SyncWorker
import com.adeelit.pdf.data.repository.AppTheme
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.model.UserProfile
import com.adeelit.pdf.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val preferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository
) : AndroidViewModel(application) {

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
        preferencesRepository.appLockEnabled,
        authRepository.currentUser,
        preferencesRepository.lastSuccessfulSyncAt,
        preferencesRepository.lastSyncFailed,
        preferencesRepository.notifyOnComplete,
        isBackupRunningFlow
    ) { flows: Array<Any?> ->
        val localState = flows[0] as SettingsUiState
        val theme = flows[1] as AppTheme
        val appLock = flows[2] as Boolean
        val userProfile = flows[3] as? UserProfile
        val lastSyncAt = flows[4] as Long
        val syncFailed = flows[5] as Boolean
        val notifyOnComplete = flows[6] as Boolean
        val backupRunning = flows[7] as Boolean

        val profile = userProfile ?: UserProfile(uid = "GUEST", displayName = "Guest User", email = null, photoUrl = null, isGuest = true)
        val phase = when {
            profile.isGuest || profile.email.isNullOrEmpty() -> BackupPhase.SIGNED_OUT
            backupRunning -> BackupPhase.RUNNING
            syncFailed -> BackupPhase.FAILED
            lastSyncAt > 0L -> BackupPhase.UP_TO_DATE
            else -> BackupPhase.NEVER
        }

        localState.copy(
            currentTheme = theme,
            appLockEnabled = appLock,
            userProfile = profile,
            notificationsEnabled = notifyOnComplete,
            backupPhase = phase,
            backupStatusText = backupStatusText(phase, lastSyncAt)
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
            val sizeBytes = withContext(Dispatchers.IO) {
                runCatching { directorySize(getApplication<Application>().cacheDir) }.getOrDefault(0L)
            }
            val text = if (sizeBytes < 100 * 1024L) "Nothing to clear" else "${formatMegabytes(sizeBytes)} of temporary files"
            _localUiState.update { it.copy(cacheSizeText = text) }
        }
    }

    private fun directorySize(dir: File): Long {
        var length = 0L
        dir.listFiles()?.forEach { file ->
            length += if (file.isDirectory) directorySize(file) else file.length()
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
                val canAuth = BiometricManager.from(context).canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
                    _localUiState.update { it.copy(userMessage = getApplication<Application>().getString(R.string.vm_set_screen_lock)) }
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
                    userMessage = getApplication<Application>().getString(R.string.vm_signed_out)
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
                            userMessage = getApplication<Application>().getString(R.string.vm_account_deleted)
                        )
                    }
                },
                onFailure = {
                    _localUiState.update {
                        it.copy(
                            showDeleteAccountDialog = false,
                            userMessage = getApplication<Application>().getString(R.string.vm_account_delete_failed)
                        )
                    }
                }
            )
        }
    }

    /** Starts a real backup of the file list now. The status line follows the actual WorkManager job. */
    fun performCloudSync() {
        if (uiState.value.userProfile.isGuest) {
            _localUiState.update { it.copy(userMessage = getApplication<Application>().getString(R.string.vm_sign_in_to_backup)) }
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

    /** Clears every temporary file. Work folders touched in the last 10 minutes belong to a running task and stay. */
    fun clearCache() {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { clearTemporaryFiles(getApplication<Application>().cacheDir, System.currentTimeMillis()) }.isSuccess
            }
            loadCacheSize()
            _localUiState.update {
                it.copy(
                    showClearCacheDialog = false,
                    userMessage = if (ok) getApplication<Application>().getString(R.string.vm_temp_cleared) else getApplication<Application>().getString(R.string.vm_temp_clear_failed)
                )
            }
        }
    }

    fun clearUserMessage() {
        _localUiState.update { it.copy(userMessage = null) }
    }

    internal companion object {
        private const val RUNNING_TASK_GRACE_MS = 10 * 60 * 1000L

        fun clearTemporaryFiles(cacheDir: File, now: Long) {
            cacheDir.listFiles()?.forEach { entry ->
                if (entry.name == "work") {
                    entry.listFiles()?.forEach { job ->
                        if (now - job.lastModified() > RUNNING_TASK_GRACE_MS) job.deleteRecursively()
                    }
                } else {
                    entry.deleteRecursively()
                }
            }
        }

        fun formatMegabytes(bytes: Long): String =
            String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))

        fun backupStatusText(phase: BackupPhase, lastBackupAt: Long, now: Long = System.currentTimeMillis()): String = when (phase) {
            BackupPhase.SIGNED_OUT -> "Sign in to back up automatically"
            BackupPhase.RUNNING -> "Backing up..."
            BackupPhase.FAILED -> "Backup failed. Check your internet connection and tap Back up now."
            BackupPhase.UP_TO_DATE -> "Last backup: ${ageText(lastBackupAt, now)}"
            BackupPhase.NEVER -> "Not backed up yet"
        }

        fun ageText(then: Long, now: Long): String {
            val elapsed = (now - then).coerceAtLeast(0L)
            return when {
                elapsed < 60_000L -> "just now"
                elapsed < 3_600_000L -> "${elapsed / 60_000L} min ago"
                elapsed < 86_400_000L -> "${elapsed / 3_600_000L} h ago"
                else -> SimpleDateFormat("d MMM", Locale.US).format(Date(then))
            }
        }
    }
}

/** Scanner choices shown in Settings. */
data class ScannerSettings(
    val autoCapture: Boolean = true,
    val quality: ScanQuality = ScanQuality.BALANCED,
    val filter: ScanFilter = ScanFilter.ENHANCED
)
