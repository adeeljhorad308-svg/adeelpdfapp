package com.adeelit.pdf.data.repository

import android.os.Build
import com.adeelit.pdf.BuildConfig
import com.adeelit.pdf.data.local.dao.CloudDeletionDao
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.local.dao.TrashDao
import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import com.adeelit.pdf.domain.repository.CloudSyncRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.installations.FirebaseInstallations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Automatic backup of the file LIST (never the files) and of a few settings to the person's account.
 *
 * One run does, in this order:
 *  1. refreshes the profile and device record (at most twice a day),
 *  2. syncs the settings (the newest copy wins),
 *  3. marks files the person removed on this phone as deleted in the cloud,
 *  4. uploads new and renamed entries in batches,
 *  5. downloads only entries that changed since the last run.
 *
 * A normal run with nothing to do reads and writes next to nothing, so it can run often.
 */
@Singleton
class CloudSyncRepositoryImpl @Inject constructor(
    private val pdfHistoryDao: PdfHistoryDao,
    private val trashDao: TrashDao,
    private val cloudDeletionDao: CloudDeletionDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val allowedDomainsProvider: AllowedDomainsProvider
) : CloudSyncRepository {

    override fun getPendingSyncItemsFlow(): Flow<List<PdfHistoryEntity>> {
        return pdfHistoryDao.getPendingSyncItemsFlow()
    }

    override suspend fun updateSyncStatus(
        id: String,
        syncStatus: String,
        remoteId: String?,
        cloudUrl: String?,
        lastSyncedAt: Long
    ) {
        pdfHistoryDao.updateSyncStatus(
            id = id,
            syncStatus = syncStatus,
            remoteId = remoteId,
            cloudUrl = cloudUrl,
            lastSyncedAt = lastSyncedAt
        )
    }

    override suspend fun performFullSync(): Result<String> = withContext(Dispatchers.IO) {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null || user.isAnonymous) {
            return@withContext Result.success("Guest mode: local only")
        }

        val email = user.email ?: ""
        if (!allowedDomainsProvider.isEmailAllowed(email)) {
            return@withContext Result.failure(Exception("Please use your university account"))
        }

        val uid = user.uid
        val userRef = FirebaseFirestore.getInstance().collection("users").document(uid)
        val startedAt = System.currentTimeMillis()

        try {
            var state = preferencesRepository.cloudSyncState(uid)

            // 1 + 2. Profile, device and settings: only when due, so a normal run stays cheap.
            val heartbeatDue = CloudSyncPlanner.heartbeatDue(startedAt, state.lastHeartbeatAt)
            val settingsDirty = preferencesRepository.syncedSettings().updatedAt > state.settingsPushedAt
            if (heartbeatDue) {
                writeProfile(userRef, user.displayName, email, AuthRepositoryImpl.getRealProvider(user), startedAt)
                writeDevice(userRef, startedAt)
            }
            if (heartbeatDue || settingsDirty) {
                state = state.copy(settingsPushedAt = syncSettings(userRef, state.settingsPushedAt))
            }
            if (heartbeatDue) state = state.copy(lastHeartbeatAt = startedAt)

            // 3. Files the person removed on this phone must also disappear from the backup.
            val tombstones = cloudDeletionDao.getAll()
            val history = userRef.collection("history")
            for (tombstone in tombstones) {
                markDeletedInCloud(history.document(tombstone.id), startedAt)
            }
            if (tombstones.isNotEmpty()) cloudDeletionDao.deleteAll(tombstones.map { it.id })

            // 4. New and renamed entries.
            val blockedIds = tombstones.map { it.id }.toSet()
            val pending = pdfHistoryDao.getPendingSyncItems().filter { it.id !in blockedIds }
            for (chunk in pending.chunked(CloudSyncPlanner.BATCH_SIZE)) {
                val batch = FirebaseFirestore.getInstance().batch()
                for (item in chunk) {
                    batch.set(
                        history.document(item.id),
                        hashMapOf(
                            "fileName" to CloudSyncPlanner.safeFileName(item.fileName),
                            "toolType" to CloudSyncPlanner.safeToolType(item.toolTypeCode),
                            "pageCount" to CloudSyncPlanner.safePageCount(item.pageCount),
                            "sizeBytes" to CloudSyncPlanner.safeSize(item.fileSize),
                            "createdAt" to item.timestamp,
                            "updatedAt" to startedAt,
                            "deleted" to false
                        ),
                        SetOptions.merge()
                    )
                }
                batch.commit().await()
                val syncedAt = System.currentTimeMillis()
                chunk.forEach {
                    pdfHistoryDao.updateSyncStatus(it.id, "SYNCED", it.id, null, syncedAt)
                }
            }

            // 5. Entries that changed in the cloud since the last run (everything on the first run of an account).
            val from = CloudSyncPlanner.pullFrom(state.lastPullAt)
            val query = if (from > 0L) history.whereGreaterThan("updatedAt", from) else history
            val remote = query.get().await().documents.mapNotNull { doc ->
                val fileName = doc.getString("fileName") ?: return@mapNotNull null
                CloudSyncPlanner.RemoteEntry(
                    id = doc.id,
                    fileName = fileName,
                    toolType = doc.getString("toolType") ?: "cloud_sync",
                    pageCount = doc.getLong("pageCount")?.toInt() ?: 1,
                    sizeBytes = doc.getLong("sizeBytes") ?: 0L,
                    createdAt = doc.getLong("createdAt") ?: startedAt,
                    deleted = doc.getBoolean("deleted") ?: false
                )
            }
            val blocked = blockedIds + trashDao.getAllUuids()
            val toImport = CloudSyncPlanner.entriesToImport(remote, pdfHistoryDao.getAllIds().toSet(), blocked)
            if (toImport.isNotEmpty()) {
                pdfHistoryDao.insertAllIfAbsent(toImport.map { entry ->
                    PdfHistoryEntity(
                        id = entry.id,
                        fileName = entry.fileName,
                        filePath = "Documents/Adeel PDF/${entry.fileName}",
                        fileUri = "Documents/Adeel PDF/${entry.fileName}",
                        toolTypeCode = entry.toolType,
                        pageCount = entry.pageCount,
                        fileSize = entry.sizeBytes,
                        timestamp = entry.createdAt,
                        syncStatus = "SYNCED",
                        remoteId = entry.id,
                        lastSyncedAt = startedAt,
                        userId = uid,
                        syncState = "SYNCED"
                    )
                })
            }

            preferencesRepository.saveCloudSyncState(uid, state.copy(lastPullAt = startedAt))
            preferencesRepository.setLastSuccessfulSyncAt(System.currentTimeMillis())
            Result.success("Backed up")
        } catch (e: Exception) {
            Timber.e(e, "Cloud backup failed")
            Result.failure(e)
        }
    }

    private suspend fun writeProfile(
        userRef: DocumentReference,
        displayName: String?,
        email: String,
        provider: String,
        now: Long
    ) {
        userRef.set(
            hashMapOf(
                "displayName" to (displayName ?: "Adeel PDF User"),
                "email" to email,
                "provider" to provider,
                "isAnonymous" to false,
                "lastActiveAt" to now
            ),
            SetOptions.merge()
        ).await()
    }

    /** One record per phone; the oldest are dropped so at most 5 remain. A failure here never stops the backup. */
    private suspend fun writeDevice(userRef: DocumentReference, now: Long) {
        try {
            val installationId = FirebaseInstallations.getInstance().id.await()
            val devices = userRef.collection("devices")
            devices.document(installationId).set(
                hashMapOf(
                    "model" to Build.MODEL,
                    "manufacturer" to Build.MANUFACTURER,
                    "androidVersion" to Build.VERSION.RELEASE,
                    "sdkInt" to Build.VERSION.SDK_INT,
                    "appVersionName" to BuildConfig.VERSION_NAME,
                    "appVersionCode" to BuildConfig.VERSION_CODE,
                    "locale" to Locale.getDefault().toString(),
                    "lastSeenAt" to now
                ),
                SetOptions.merge()
            ).await()

            val snapshot = devices.get().await()
            if (snapshot.size() > 5) {
                snapshot.documents
                    .sortedBy { it.getLong("lastSeenAt") ?: 0L }
                    .take(snapshot.size() - 5)
                    .forEach { old ->
                        runCatching { devices.document(old.id).delete().await() }
                    }
            }
        } catch (e: Exception) {
            Timber.w(e, "Could not update the device record")
        }
    }

    /**
     * Newest copy of the settings wins. Returns the time up to which the cloud has this phone's settings.
     * Settings live in the profile document under "settings".
     */
    private suspend fun syncSettings(userRef: DocumentReference, pushedAt: Long): Long {
        val local = preferencesRepository.syncedSettings()
        val snapshot = userRef.get().await()
        @Suppress("UNCHECKED_CAST")
        val cloud = snapshot.get("settings") as? Map<String, Any?>
        val cloudUpdatedAt = (cloud?.get("updatedAt") as? Number)?.toLong()

        return when (CloudSyncPlanner.settingsAction(local.updatedAt, cloudUpdatedAt)) {
            CloudSyncPlanner.SettingsAction.APPLY_CLOUD -> {
                val c = cloud ?: return pushedAt
                preferencesRepository.applySyncedSettings(
                    local.copy(
                        theme = c["theme"] as? String ?: local.theme,
                        notifyOnComplete = c["notifyOnComplete"] as? Boolean ?: local.notifyOnComplete,
                        scanAutoCapture = c["scanAutoCapture"] as? Boolean ?: local.scanAutoCapture,
                        scanQuality = c["scanQuality"] as? String ?: local.scanQuality,
                        scanFilter = c["scanFilter"] as? String ?: local.scanFilter,
                        updatedAt = cloudUpdatedAt ?: local.updatedAt
                    )
                )
                cloudUpdatedAt ?: pushedAt
            }
            CloudSyncPlanner.SettingsAction.PUSH_LOCAL -> {
                userRef.set(
                    hashMapOf(
                        "settings" to hashMapOf(
                            "theme" to local.theme,
                            "notifyOnComplete" to local.notifyOnComplete,
                            "scanAutoCapture" to local.scanAutoCapture,
                            "scanQuality" to local.scanQuality,
                            "scanFilter" to local.scanFilter,
                            "updatedAt" to local.updatedAt
                        )
                    ),
                    SetOptions.merge()
                ).await()
                local.updatedAt
            }
            CloudSyncPlanner.SettingsAction.NONE -> maxOf(pushedAt, local.updatedAt)
        }
    }

    /**
     * Marks one backed-up entry as deleted. An entry that was never backed up, or that is already gone from the
     * cloud, needs nothing. The entry is read first on purpose: the cloud rules judge an update of a missing entry
     * as an invalid write (PERMISSION_DENIED, not NOT_FOUND), which used to stop the whole backup for good.
     */
    private suspend fun markDeletedInCloud(doc: DocumentReference, now: Long) {
        if (!doc.get().await().exists()) return
        try {
            doc.update(mapOf("deleted" to true, "updatedAt" to now)).await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) throw e
        }
    }
}
