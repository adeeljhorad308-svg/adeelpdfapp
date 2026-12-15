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

    @Inject
    lateinit var autoBackupScheduler: com.adeelit.pdf.core.work.AutoBackupScheduler

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()

        try {
            deleteSharedPreferences("adeel_auth_prefs")
        } catch (_: Exception) {}

        // 1. Initialize PDFBox
        PDFBoxResourceLoader.init(this)

        // 2. Initialize Firebase App Check
        com.adeelit.pdf.core.common.AppCheckInstaller.install(this)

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

        // 3b. Automatic daily backup of the file list (no-op for guests)
        com.adeelit.pdf.core.work.SyncWorker.schedulePeriodic(this)

        // 3c. Back up right after the list changes (new, renamed or removed file); waits for a network by itself
        autoBackupScheduler.start()

        // 4. Preload Scanner module silently in background & stale cache cleanup on IO thread
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            com.adeelit.pdf.core.pdf.ScannerModuleInitializer.preloadScannerModule(this@AdeelPdfApp)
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
