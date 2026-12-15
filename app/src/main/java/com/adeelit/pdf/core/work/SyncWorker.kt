package com.adeelit.pdf.core.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.repository.CloudSyncRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import timber.log.Timber

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val cloudSyncRepository: CloudSyncRepository,
    private val preferencesRepository: UserPreferencesRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val result = cloudSyncRepository.performFullSync()
            if (result.isSuccess) {
                // CloudSyncRepository records the sync time itself, and only for real (signed-in) syncs.
                Result.success()
            } else {
                preferencesRepository.setLastSyncFailed(true)
                Result.retry()
            }
        } catch (e: Exception) {
            Timber.e(e, "SyncWorker failed")
            preferencesRepository.setLastSyncFailed(true)
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "AdeelPdfSyncWork"
        const val PERIODIC_WORK_NAME = "AdeelPdfPeriodicSyncWork"

        /** Automatic backup: once a day on any network. Does nothing for guests. */
        fun schedulePeriodic(context: Context) {
            val constraints = androidx.work.Constraints.Builder()
                .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                .build()
            val request = androidx.work.PeriodicWorkRequestBuilder<SyncWorker>(1, java.util.concurrent.TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()
            androidx.work.WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        /** [replace] restarts a queued or failing job right now (used by the Back up now button). */
        fun enqueueSync(context: Context, replace: Boolean = false) {
            val constraints = androidx.work.Constraints.Builder()
                .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                .build()

            val workRequest = androidx.work.OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    androidx.work.BackoffPolicy.EXPONENTIAL,
                    androidx.work.WorkRequest.MIN_BACKOFF_MILLIS,
                    java.util.concurrent.TimeUnit.MILLISECONDS
                )
                .build()

            androidx.work.WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    WORK_NAME,
                    if (replace) androidx.work.ExistingWorkPolicy.REPLACE else androidx.work.ExistingWorkPolicy.KEEP,
                    workRequest
                )
        }
    }
}
