package com.adeelit.pdf.feature.home

import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import com.adeelit.pdf.domain.model.ToolItem
import com.adeelit.pdf.domain.model.UserProfile

data class HomeUiState(
    val searchQuery: String = "",
    val filteredTools: List<ToolItem> = emptyList(),
    val recentFiles: List<PdfHistoryEntity> = emptyList(),
    val isPrivacyBannerDismissed: Boolean = false,
    val userProfile: UserProfile = UserProfile(uid = "GUEST", displayName = "Guest User", email = null, photoUrl = null, isGuest = true),
    val isDebugBuild: Boolean = true
)
