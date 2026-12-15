package com.adeelit.pdf.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adeelit.pdf.BuildConfig
import com.adeelit.pdf.core.common.cleanDisplayName
import com.adeelit.pdf.core.files.FileAvailabilityChecker
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.model.ToolCatalog
import com.adeelit.pdf.domain.model.UserProfile
import com.adeelit.pdf.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository,
    private val pdfHistoryDao: PdfHistoryDao,
    private val fileAvailabilityChecker: FileAvailabilityChecker
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _showSignOutDialog = MutableStateFlow(false)
    private val _showDeleteAccountDialog = MutableStateFlow(false)

    /** The last few PDFs the person made, newest first, only files that are still on the phone. */
    private val recentsRefresh = MutableStateFlow(0)

    /** Called when Home comes back to the front: a file may have been deleted or moved meanwhile. */
    fun refreshRecents() {
        fileAvailabilityChecker.invalidate()
        recentsRefresh.value++
    }

    private val recentFiles: Flow<List<RecentFile>> = combine(pdfHistoryDao.getAllHistoryFlow(), recentsRefresh) { history, _ -> history }
        .map { history ->
            history.asSequence()
                .filter { it.fileName.endsWith(".pdf", ignoreCase = true) }
                .filter { fileAvailabilityChecker.checkExists(it.id, it.filePath, it.fileUri) }
                .take(8)
                .map { RecentFile(id = it.id, displayName = cleanDisplayName(it.fileName), uri = it.fileUri, pageCount = it.pageCount, timestamp = it.timestamp) }
                .toList()
        }
        .flowOn(Dispatchers.IO)

    val uiState: StateFlow<HomeUiState> = combine(
        _searchQuery,
        preferencesRepository.isPrivacyBannerDismissed,
        authRepository.currentUser,
        _showSignOutDialog,
        _showDeleteAccountDialog
    ) { query, isBannerDismissed, userProfile, showSignOut, showDelete ->
        HomeUiState(
            searchQuery = query,
            filteredTools = ToolCatalog.searchTools(query, isDebug = BuildConfig.DEBUG),
            isPrivacyBannerDismissed = isBannerDismissed,
            userProfile = userProfile ?: UserProfile(uid = "GUEST", displayName = "Guest User", email = null, photoUrl = null, isGuest = true),
            isDebugBuild = BuildConfig.DEBUG,
            showSignOutDialog = showSignOut,
            showDeleteAccountDialog = showDelete
        )
    }.combine(recentFiles) { state, recent ->
        state.copy(recentFiles = recent)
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

    fun showSignOutDialog() {
        _showSignOutDialog.value = true
    }

    fun dismissSignOutDialog() {
        _showSignOutDialog.value = false
    }

    fun showDeleteAccountDialog() {
        _showDeleteAccountDialog.value = true
    }

    fun dismissDeleteAccountDialog() {
        _showDeleteAccountDialog.value = false
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                authRepository.signOut()
            } catch (_: Exception) {}
            _showSignOutDialog.value = false
        }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            try {
                authRepository.deleteAccount()
            } catch (_: Exception) {}
            _showDeleteAccountDialog.value = false
        }
    }
}
