package com.adeelit.pdf.core.common

import android.content.Context
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import timber.log.Timber

object AppCheckInstaller {
    fun install(context: Context) {
        try {
            val firebaseAppCheck = FirebaseAppCheck.getInstance()
            firebaseAppCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
            Timber.d("AppCheck Play Integrity Provider installed successfully")
        } catch (e: Exception) {
            Timber.w(e, "App Check release initialization failed")
        }
    }
}
