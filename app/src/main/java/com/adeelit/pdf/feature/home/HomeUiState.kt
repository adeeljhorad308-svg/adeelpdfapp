package com.adeelit.pdf.feature.home

import com.adeelit.pdf.domain.model.ToolItem
import com.adeelit.pdf.domain.model.UserProfile

/** A file shown in the "Recent files" row on Home. */
data class RecentFile(
    val id: String,
    val displayName: String,
    val uri: String,
    val pageCount: Int,
    val timestamp: Long = 0L
)

data class HomeUiState(
    val searchQuery: String = "",
    val filteredTools: List<ToolItem> = emptyList(),
    val isPrivacyBannerDismissed: Boolean = false,
    val userProfile: UserProfile = UserProfile(uid = "GUEST", displayName = "Guest User", email = null, photoUrl = null, isGuest = true),
    val isDebugBuild: Boolean = true,
    val showSignOutDialog: Boolean = false,
    val showDeleteAccountDialog: Boolean = false,
    val recentFiles: List<RecentFile> = emptyList()
)
