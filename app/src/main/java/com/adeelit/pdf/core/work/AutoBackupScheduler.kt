package com.adeelit.pdf.core.work

import android.content.Context
import androidx.work.ExistingWorkPolicy
import com.adeelit.pdf.data.local.dao.CloudDeletionDao
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.repository.AuthRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Makes the cloud backup automatic: whenever the list gains a new or renamed file, or a file is removed,
 * and the person is signed in with a university account, a backup is queued. It waits for a network by itself.
 */
@Singleton
class AutoBackupScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pdfHistoryDao: PdfHistoryDao,
    private val cloudDeletionDao: CloudDeletionDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var started = false

    @OptIn(FlowPreview::class)
    fun start() {
        if (started) return
        started = true
        scope.launch {
            var previous = 0
            combine(pdfHistoryDao.pendingCountFlow(), cloudDeletionDao.countFlow()) { pending, deletions ->
                pending + deletions
            }
                .distinctUntilChanged()
                .debounce(DEBOUNCE_MS)
                .collect { waiting ->
                    // Only more waiting changes mean new work. Fewer means a backup just finished.
                    val hasNewWork = waiting > 0 && waiting >= previous
                    previous = waiting
                    val user = authRepository.currentUser.value
                    if (hasNewWork && user != null && !user.isGuest) {
                        SyncWorker.enqueueSync(context, policy = ExistingWorkPolicy.APPEND_OR_REPLACE)
                    }
                }
        }
        // A changed setting (theme, task alerts, scanner choices) is backed up shortly after too.
        scope.launch {
            preferencesRepository.syncedSettingsUpdatedAt
                .distinctUntilChanged()
                .drop(1)
                .debounce(SETTINGS_DEBOUNCE_MS)
                .collect {
                    val user = authRepository.currentUser.value
                    if (user != null && !user.isGuest) {
                        SyncWorker.enqueueSync(context, policy = ExistingWorkPolicy.APPEND_OR_REPLACE)
                    }
                }
        }
    }

    private companion object {
        const val DEBOUNCE_MS = 3_000L
        const val SETTINGS_DEBOUNCE_MS = 5_000L
    }
}
