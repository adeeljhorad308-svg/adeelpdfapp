package com.adeelit.pdf.data.repository

import com.adeelit.pdf.R
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AllowedDomainsProvider @Inject constructor() {

    private var cachedDomainsRaw: String = "student.uol.edu.pk"

    fun isEmailAllowedSync(email: String): Boolean {
        return isDomainAllowed(email, cachedDomainsRaw)
    }

    suspend fun isEmailAllowed(email: String): Boolean {
        if (email.isBlank()) return false
        return try {
            val remoteConfig = FirebaseRemoteConfig.getInstance()
            val configSettings = FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(3600)
                .build()
            remoteConfig.setConfigSettingsAsync(configSettings)
            remoteConfig.setDefaultsAsync(R.xml.remote_config_defaults)
            remoteConfig.fetchAndActivate().await()

            val allowedDomainsRaw = remoteConfig.getString("allowed_email_domains").trim()
            if (allowedDomainsRaw.isNotBlank()) {
                cachedDomainsRaw = allowedDomainsRaw
            }
            isDomainAllowed(email, cachedDomainsRaw)
        } catch (_: Exception) {
            isDomainAllowed(email, cachedDomainsRaw)
        }
    }

    companion object {
        fun isDomainAllowed(email: String, allowedDomainsRaw: String = "student.uol.edu.pk"): Boolean {
            if (email.isBlank()) return false
            val trimmed = allowedDomainsRaw.trim()
            if (trimmed.isEmpty()) return true

            val domains = trimmed.split(",").map { it.lowercase().trim() }.filter { it.isNotEmpty() }
            if (domains.isEmpty()) return true

            val lowerEmail = email.lowercase().trim()
            return domains.any { domain ->
                lowerEmail.endsWith("@$domain")
            }
        }
    }
}
