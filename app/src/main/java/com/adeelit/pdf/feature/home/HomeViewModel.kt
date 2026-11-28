package com.adeelit.pdf.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.BuildConfig
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.model.ToolCatalog
import com.adeelit.pdf.domain.model.UserProfile
import com.adeelit.pdf.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val pdfHistoryDao: PdfHistoryDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")

    val uiState: StateFlow<HomeUiState> = combine(
        _searchQuery,
        pdfHistoryDao.getAllHistoryFlow(),
        preferencesRepository.isPrivacyBannerDismissed,
        authRepository.currentUser
    ) { query, historyList, isBannerDismissed, userProfile ->
        HomeUiState(
            searchQuery = query,
            filteredTools = ToolCatalog.searchTools(query, isDebug = BuildConfig.DEBUG),
            recentFiles = historyList.take(5),
            isPrivacyBannerDismissed = isBannerDismissed,
            userProfile = userProfile ?: UserProfile(uid = "GUEST", displayName = "Guest User", email = null, photoUrl = null, isGuest = true),
            isDebugBuild = BuildConfig.DEBUG
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(filteredTools = ToolCatalog.searchTools("", isDebug = BuildConfig.DEBUG))
    )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun clearSearch() {
        onSearchQueryChanged("")
    }

    fun dismissPrivacyBanner() {
        viewModelScope.launch {
            preferencesRepository.setPrivacyBannerDismissed(true)
        }
    }
}
