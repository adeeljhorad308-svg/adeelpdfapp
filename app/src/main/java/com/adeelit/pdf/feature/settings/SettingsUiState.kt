package com.adeelit.pdf.feature.settings

import com.adeelit.pdf.data.repository.AppTheme
import com.adeelit.pdf.domain.model.UserProfile

sealed interface SyncStatus {
    object Idle : SyncStatus
    object Syncing : SyncStatus
    data class Success(val message: String) : SyncStatus
    data class Error(val errorMessage: String) : SyncStatus
}

data class SettingsUiState(
    val currentTheme: AppTheme = AppTheme.SYSTEM,
    val currentLanguage: String = "en",
    val userProfile: UserProfile = UserProfile(uid = "GUEST", displayName = "Guest User", email = null, photoUrl = null, isGuest = true),
    val syncStatus: SyncStatus = SyncStatus.Idle,
    val lastSyncTimeText: String? = null,
    val showClearCacheDialog: Boolean = false,
    val userMessage: String? = null
)
