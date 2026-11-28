package com.adeelit.pdf.core.common

import android.content.Context
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import timber.log.Timber

object AppCheckInstaller {
    fun install(context: Context) {
        try {
            val firebaseAppCheck = FirebaseAppCheck.getInstance()
            firebaseAppCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Timber.d("AppCheck Debug Provider installed successfully")
        } catch (e: Exception) {
            Timber.w(e, "App Check debug initialization failed")
        }
    }
}
