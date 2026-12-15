package com.adeelit.pdf.feature.settings

import com.adeelit.pdf.data.repository.AppTheme
import com.adeelit.pdf.domain.model.UserProfile

/** Where the automatic cloud backup stands, as the person should see it. */
enum class BackupPhase { SIGNED_OUT, RUNNING, FAILED, UP_TO_DATE, NEVER }

data class SettingsUiState(
    val currentTheme: AppTheme = AppTheme.SYSTEM,
    val userProfile: UserProfile = UserProfile(uid = "GUEST", displayName = "Guest User", email = null, photoUrl = null, isGuest = true),
    val appLockEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val backupPhase: BackupPhase = BackupPhase.SIGNED_OUT,
    val backupStatusText: String = "",
    val cacheSizeText: String = "Calculating...",
    val showThemeDialog: Boolean = false,
    val showClearCacheDialog: Boolean = false,
    val showSignOutDialog: Boolean = false,
    val showDeleteAccountDialog: Boolean = false,
    val showAccountDetailsDialog: Boolean = false,
    val userMessage: String? = null
) {
    val isBackupRunning: Boolean get() = backupPhase == BackupPhase.RUNNING
}
