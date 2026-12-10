package com.adeelit.pdf.data.repository

import android.os.Build
import com.adeelit.pdf.BuildConfig
import com.adeelit.pdf.data.local.dao.PdfHistoryDao
import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import com.adeelit.pdf.domain.repository.CloudSyncRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.installations.FirebaseInstallations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CloudSyncRepositoryImpl @Inject constructor(
    private val pdfHistoryDao: PdfHistoryDao,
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
        val firestore = FirebaseFirestore.getInstance()

        try {
            // 1. Sync User Profile Metadata
            val userRef = firestore.collection("users").document(uid)
            val realProvider = AuthRepositoryImpl.getRealProvider(user)
            val profileData = hashMapOf(
                "displayName" to (user.displayName ?: "Adeel PDF User"),
                "email" to email,
                "provider" to realProvider,
                "isAnonymous" to false,
                "lastActiveAt" to System.currentTimeMillis()
            )
            userRef.set(profileData, SetOptions.merge()).await()

            // 2. Sync Device Registration Metadata (users/{uid}/devices/{installationId})
            try {
                val installationId = FirebaseInstallations.getInstance().id.await()
                val deviceData = hashMapOf(
                    "model" to Build.MODEL,
                    "manufacturer" to Build.MANUFACTURER,
                    "androidVersion" to Build.VERSION.RELEASE,
                    "sdkInt" to Build.VERSION.SDK_INT,
                    "appVersionName" to BuildConfig.VERSION_NAME,
                    "appVersionCode" to BuildConfig.VERSION_CODE,
                    "locale" to Locale.getDefault().toString(),
                    "lastSeenAt" to System.currentTimeMillis()
                )
                val devicesCollection = userRef.collection("devices")
                devicesCollection.document(installationId).set(deviceData, SetOptions.merge()).await()

                // Delete oldest devices so at most 5 remain
                val devicesSnapshot = devicesCollection.get().await()
                if (devicesSnapshot.size() > 5) {
                    val docsSorted = devicesSnapshot.documents.sortedBy { doc ->
                        doc.getLong("lastSeenAt") ?: 0L
                    }
                    val docsToDelete = docsSorted.take(devicesSnapshot.size() - 5)
                    for (doc in docsToDelete) {
                        try {
                            devicesCollection.document(doc.id).delete().await()
                        } catch (e: Exception) {
                            Timber.w(e, "Could not delete old device doc ${doc.id}")
                        }
                    }
                }
            } catch (e: Exception) {
                Timber.w(e, "Could not sync device installation metadata")
            }

            // 3. Sync Local PDF Metadata to Firestore (users/{uid}/history/{docId}) - NO filePath in cloud!
            val localHistory = pdfHistoryDao.getAllHistoryFlow().first()
            var syncedCount = 0

            for (item in localHistory) {
                val docData = hashMapOf(
                    "fileName" to item.fileName,
                    "toolType" to item.toolTypeCode,
                    "pageCount" to item.pageCount,
                    "sizeBytes" to item.fileSize,
                    "createdAt" to item.timestamp,
                    "updatedAt" to System.currentTimeMillis(),
                    "deleted" to false
                )

                userRef.collection("history")
                    .document(item.id)
                    .set(docData, SetOptions.merge())
                    .await()

                pdfHistoryDao.updateSyncStatus(
                    id = item.id,
                    syncStatus = "SYNCED",
                    remoteId = item.id,
                    cloudUrl = null,
                    lastSyncedAt = System.currentTimeMillis()
                )
                syncedCount++
            }

            // 4. Restore Remote History Records to Room DB
            val remoteDocs = userRef.collection("history").get().await()
            for (doc in remoteDocs.documents) {
                val isDeleted = doc.getBoolean("deleted") ?: false
                if (isDeleted) continue

                val remoteId = doc.id
                val fileName = doc.getString("fileName") ?: continue
                val sizeBytes = doc.getLong("sizeBytes") ?: 0L
                val pageCount = doc.getLong("pageCount")?.toInt() ?: 1
                val toolType = doc.getString("toolType") ?: "cloud_sync"
                val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()

                val existsLocally = localHistory.any { it.fileName == fileName }
                if (!existsLocally) {
                    pdfHistoryDao.insertHistory(
                        PdfHistoryEntity(
                            id = remoteId,
                            fileName = fileName,
                            filePath = "Documents/Adeel PDF/$fileName",
                            fileUri = "Documents/Adeel PDF/$fileName",
                            toolTypeCode = toolType,
                            pageCount = pageCount,
                            fileSize = sizeBytes,
                            timestamp = createdAt,
                            syncStatus = "SYNCED",
                            remoteId = remoteId,
                            lastSyncedAt = System.currentTimeMillis(),
                            userId = uid,
                            syncState = "SYNCED"
                        )
                    )
                }
            }

            val syncTime = System.currentTimeMillis()
            preferencesRepository.setLastSuccessfulSyncAt(syncTime)

            val timeStr = SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.US).format(Date(syncTime))
            Result.success("Backed up · $timeStr")
        } catch (e: Exception) {
            Timber.e(e, "Firebase Cloud Sync failed")
            Result.failure(e)
        }
    }
}
