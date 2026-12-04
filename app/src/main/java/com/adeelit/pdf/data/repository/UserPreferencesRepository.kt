package com.adeelit.pdf.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

enum class AppTheme {
    SYSTEM, LIGHT, DARK
}

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val THEME_KEY = stringPreferencesKey("app_theme")
    private val LANGUAGE_KEY = stringPreferencesKey("app_language")
    private val PRIVACY_BANNER_KEY = booleanPreferencesKey("privacy_banner_dismissed")
    private val ONBOARDING_DONE_KEY = booleanPreferencesKey("onboarding_done")
    private val SAVED_DOC_COUNT_KEY = intPreferencesKey("saved_doc_count")
    private val LAST_SIGNIN_PROMPT_KEY = longPreferencesKey("last_signin_prompt_timestamp")
    private val APP_LOCK_KEY = booleanPreferencesKey("app_lock_enabled")
    private val LAST_SUCCESSFUL_SYNC_KEY = longPreferencesKey("last_successful_sync_at")

    val appTheme: Flow<AppTheme> = context.dataStore.data.map { preferences ->
        when (preferences[THEME_KEY]) {
            "LIGHT" -> AppTheme.LIGHT
            "DARK" -> AppTheme.DARK
            else -> AppTheme.SYSTEM
        }
    }

    val appLanguage: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[LANGUAGE_KEY] ?: "en"
    }

    val isPrivacyBannerDismissed: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PRIVACY_BANNER_KEY] ?: false
    }

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[ONBOARDING_DONE_KEY] ?: false
    }

    val savedDocCount: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[SAVED_DOC_COUNT_KEY] ?: 0
    }

    val lastSignInPromptTimestamp: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[LAST_SIGNIN_PROMPT_KEY] ?: 0L
    }

    val appLockEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[APP_LOCK_KEY] ?: false
    }

    val lastSuccessfulSyncAt: Flow<Long> = context.dataStore.data.map { preferences ->
        preferences[LAST_SUCCESSFUL_SYNC_KEY] ?: 0L
    }

    private val LAST_SYNC_FAILED_KEY = booleanPreferencesKey("last_sync_failed")

    val lastSyncFailed: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[LAST_SYNC_FAILED_KEY] ?: false
    }

    suspend fun setAppTheme(theme: AppTheme) {
        context.dataStore.edit { preferences ->
            preferences[THEME_KEY] = theme.name
        }
    }

    suspend fun setAppLanguage(languageCode: String) {
        context.dataStore.edit { preferences ->
            preferences[LANGUAGE_KEY] = languageCode
        }
    }

    suspend fun setPrivacyBannerDismissed(dismissed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PRIVACY_BANNER_KEY] = dismissed
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ONBOARDING_DONE_KEY] = done
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[APP_LOCK_KEY] = enabled
        }
    }

    suspend fun setLastSuccessfulSyncAt(timestamp: Long = System.currentTimeMillis()) {
        context.dataStore.edit { preferences ->
            preferences[LAST_SUCCESSFUL_SYNC_KEY] = timestamp
            preferences[LAST_SYNC_FAILED_KEY] = false
        }
    }

    suspend fun setLastSyncFailed(failed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[LAST_SYNC_FAILED_KEY] = failed
        }
    }

    suspend fun incrementSavedDocCount() {
        context.dataStore.edit { preferences ->
            val current = preferences[SAVED_DOC_COUNT_KEY] ?: 0
            preferences[SAVED_DOC_COUNT_KEY] = current + 1
        }
    }

    suspend fun updateLastSignInPromptTimestamp(timestamp: Long = System.currentTimeMillis()) {
        context.dataStore.edit { preferences ->
            preferences[LAST_SIGNIN_PROMPT_KEY] = timestamp
        }
    }
}
