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
                preferencesRepository.setLastSuccessfulSyncAt()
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

        fun enqueueSync(context: Context) {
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
                    androidx.work.ExistingWorkPolicy.KEEP,
                    workRequest
                )
        }
    }
}
