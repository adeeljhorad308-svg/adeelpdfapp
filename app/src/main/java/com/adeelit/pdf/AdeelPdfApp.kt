package com.adeelit.pdf

import android.app.Application
import android.os.StrictMode
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class AdeelPdfApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()

        // 1. Initialize PDFBox
        PDFBoxResourceLoader.init(this)

        // 2. Initialize Firebase App Check
        try {
            val firebaseAppCheck = com.google.firebase.appcheck.FirebaseAppCheck.getInstance()
            firebaseAppCheck.installAppCheckProviderFactory(
                if (BuildConfig.DEBUG) {
                    com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory.getInstance()
                } else {
                    com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory.getInstance()
                }
            )
            if (BuildConfig.DEBUG) {
                Timber.d("AppCheck debug token instructions: Set up debug provider in Firebase Console using debug token generated in logcat.")
            }
        } catch (e: Exception) {
            Timber.w(e, "App Check initialization failed")
        }

        // 3. Logging and StrictMode in Debug
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectAll()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedSqlLiteObjects()
                    .detectLeakedClosableObjects()
                    .penaltyLog()
                    .build()
            )
        }

        // 4. Stale cache cleanup on IO thread
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            cleanStaleCache()
        }
    }

    private fun cleanStaleCache() {
        try {
            val workDir = File(cacheDir, "work")
            if (workDir.exists() && workDir.isDirectory) {
                val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
                workDir.listFiles()?.forEach { file ->
                    if (file.lastModified() < cutoff) {
                        file.deleteRecursively()
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to clean stale cache")
        }
    }
}
