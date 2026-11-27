package com.adeelit.pdf.data.repository

import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AllowedDomainsProvider @Inject constructor() {
    suspend fun isEmailAllowed(email: String): Boolean {
        if (email.isBlank()) return false
        return try {
            val remoteConfig = FirebaseRemoteConfig.getInstance()
            remoteConfig.fetchAndActivate().await()
            val allowedDomain = remoteConfig.getString("allowed_email_domains").trim()
            if (allowedDomain.isEmpty()) {
                true // Empty = any verified email
            } else {
                email.lowercase().endsWith("@${allowedDomain.lowercase()}")
            }
        } catch (_: Exception) {
            email.lowercase().endsWith("@student.uol.edu.pk")
        }
    }
}
