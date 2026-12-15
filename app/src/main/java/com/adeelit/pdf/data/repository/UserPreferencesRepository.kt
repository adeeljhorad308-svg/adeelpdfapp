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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

enum class AppTheme {
    SYSTEM, LIGHT, DARK
}

/** The choices that follow the person's account to a new phone. App lock is not one of them: it belongs to the device. */
data class SyncedSettings(
    val theme: String,
    val notifyOnComplete: Boolean,
    val scanAutoCapture: Boolean,
    val scanQuality: String,
    val scanFilter: String,
    val updatedAt: Long
)

/** What the cloud backup remembers between runs. */
data class CloudSyncState(
    val lastPullAt: Long = 0L,
    val lastHeartbeatAt: Long = 0L,
    val settingsPushedAt: Long = 0L
)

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

    private val NOTIFY_ON_COMPLETE_KEY = booleanPreferencesKey("notify_on_complete")

    /** Show a notification when a task finishes while the app is in the background. On by default. */
    val notifyOnComplete: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[NOTIFY_ON_COMPLETE_KEY] ?: true
    }

    suspend fun setNotifyOnComplete(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[NOTIFY_ON_COMPLETE_KEY] = enabled
            touchSettings(preferences)
        }
    }

    // --- Settings that follow the person's account (theme, task alerts, scanner choices) ---

    private val SETTINGS_UPDATED_AT_KEY = longPreferencesKey("settings_updated_at")

    /** Marks the synced settings as changed now, so the next backup uploads them. */
    private fun touchSettings(preferences: androidx.datastore.preferences.core.MutablePreferences) {
        preferences[SETTINGS_UPDATED_AT_KEY] = System.currentTimeMillis()
    }

    /** Changes whenever a setting that follows the account is changed on this phone or applied from the cloud. */
    val syncedSettingsUpdatedAt: Flow<Long> = context.dataStore.data.map { it[SETTINGS_UPDATED_AT_KEY] ?: 0L }

    suspend fun syncedSettings(): SyncedSettings {
        val p = context.dataStore.data.first()
        return SyncedSettings(
            theme = (p[THEME_KEY] ?: AppTheme.SYSTEM.name),
            notifyOnComplete = p[NOTIFY_ON_COMPLETE_KEY] ?: true,
            scanAutoCapture = p[SCAN_AUTO_CAPTURE_KEY] ?: true,
            scanQuality = p[SCAN_QUALITY_KEY] ?: "BALANCED",
            scanFilter = p[SCAN_FILTER_KEY] ?: "ENHANCED",
            updatedAt = p[SETTINGS_UPDATED_AT_KEY] ?: 0L
        )
    }

    /** Applies settings that came from the cloud. They keep the cloud's timestamp so they are not uploaded again. */
    suspend fun applySyncedSettings(settings: SyncedSettings) {
        context.dataStore.edit { p ->
            if (AppTheme.entries.any { it.name == settings.theme }) p[THEME_KEY] = settings.theme
            p[NOTIFY_ON_COMPLETE_KEY] = settings.notifyOnComplete
            p[SCAN_AUTO_CAPTURE_KEY] = settings.scanAutoCapture
            p[SCAN_QUALITY_KEY] = settings.scanQuality
            p[SCAN_FILTER_KEY] = settings.scanFilter
            p[SETTINGS_UPDATED_AT_KEY] = settings.updatedAt
            p[SETTINGS_PUSHED_AT_KEY] = settings.updatedAt
        }
    }

    // --- Bookkeeping of the cloud backup ---

    private val SYNC_UID_KEY = stringPreferencesKey("sync_uid")
    private val SYNC_LAST_PULL_KEY = longPreferencesKey("sync_last_pull_at")
    private val SYNC_HEARTBEAT_KEY = longPreferencesKey("sync_heartbeat_at")
    private val SETTINGS_PUSHED_AT_KEY = longPreferencesKey("settings_pushed_at")

    suspend fun cloudSyncState(uid: String): CloudSyncState {
        val p = context.dataStore.data.first()
        // A different account starts from scratch, so one person's list never leaks into another's.
        if (p[SYNC_UID_KEY] != uid) return CloudSyncState()
        return CloudSyncState(
            lastPullAt = p[SYNC_LAST_PULL_KEY] ?: 0L,
            lastHeartbeatAt = p[SYNC_HEARTBEAT_KEY] ?: 0L,
            settingsPushedAt = p[SETTINGS_PUSHED_AT_KEY] ?: 0L
        )
    }

    suspend fun saveCloudSyncState(uid: String, state: CloudSyncState) {
        context.dataStore.edit { p ->
            p[SYNC_UID_KEY] = uid
            p[SYNC_LAST_PULL_KEY] = state.lastPullAt
            p[SYNC_HEARTBEAT_KEY] = state.lastHeartbeatAt
            p[SETTINGS_PUSHED_AT_KEY] = state.settingsPushedAt
        }
    }

    private val SCAN_AUTO_CAPTURE_KEY = booleanPreferencesKey("scan_auto_capture")
    private val SCAN_QUALITY_KEY = stringPreferencesKey("scan_quality")
    private val SCAN_FILTER_KEY = stringPreferencesKey("scan_default_filter")

    /** Scanner takes the photo by itself when a document is steady. On by default. */
    val scanAutoCapture: Flow<Boolean> = context.dataStore.data.map { it[SCAN_AUTO_CAPTURE_KEY] ?: true }

    /** Name of a ScanQuality value (SMALL, BALANCED, HIGH). */
    val scanQuality: Flow<String> = context.dataStore.data.map { it[SCAN_QUALITY_KEY] ?: "BALANCED" }

    /** Name of a ScanFilter value used for new pages. */
    val scanDefaultFilter: Flow<String> = context.dataStore.data.map { it[SCAN_FILTER_KEY] ?: "ENHANCED" }

    suspend fun setScanAutoCapture(enabled: Boolean) {
        context.dataStore.edit {
            it[SCAN_AUTO_CAPTURE_KEY] = enabled
            touchSettings(it)
        }
    }

    suspend fun setScanQuality(name: String) {
        context.dataStore.edit {
            it[SCAN_QUALITY_KEY] = name
            touchSettings(it)
        }
    }

    suspend fun setScanDefaultFilter(name: String) {
        context.dataStore.edit {
            it[SCAN_FILTER_KEY] = name
            touchSettings(it)
        }
    }

    suspend fun setAppTheme(theme: AppTheme) {
        context.dataStore.edit { preferences ->
            preferences[THEME_KEY] = theme.name
            touchSettings(preferences)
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
