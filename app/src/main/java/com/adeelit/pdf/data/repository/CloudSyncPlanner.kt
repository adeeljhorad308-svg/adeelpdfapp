package com.adeelit.pdf.data.repository

/**
 * The decisions of the cloud backup that do not need Firebase, kept apart so they can be unit tested.
 */
object CloudSyncPlanner {

    /** One backed-up file list entry as stored in the cloud. */
    data class RemoteEntry(
        val id: String,
        val fileName: String,
        val toolType: String,
        val pageCount: Int,
        val sizeBytes: Long,
        val createdAt: Long,
        val deleted: Boolean
    )

    enum class SettingsAction { NONE, PUSH_LOCAL, APPLY_CLOUD }

    /** Device and profile details are refreshed at most this often, so a normal sync stays almost free. */
    const val HEARTBEAT_INTERVAL_MS = 12L * 60 * 60 * 1000

    /** Clocks of two phones differ a little. Pulling a few minutes back makes sure nothing is skipped. */
    const val PULL_OVERLAP_MS = 10L * 60 * 1000

    /** Firestore allows 500 operations per batch. */
    const val BATCH_SIZE = 400

    /**
     * Entries that must be added to this phone's list: not deleted in the cloud, not already here, and not
     * something the person removed on this phone (waiting to be marked as deleted, or in Recently Deleted).
     */
    fun entriesToImport(
        remote: List<RemoteEntry>,
        localIds: Set<String>,
        blockedIds: Set<String>
    ): List<RemoteEntry> = remote.filter {
        !it.deleted && it.fileName.isNotBlank() && it.id !in localIds && it.id !in blockedIds
    }

    /** Where the incremental download starts. The first sync of an account downloads everything. */
    fun pullFrom(lastPullAt: Long): Long =
        if (lastPullAt <= 0L) 0L else (lastPullAt - PULL_OVERLAP_MS).coerceAtLeast(0L)

    fun heartbeatDue(now: Long, lastHeartbeatAt: Long): Boolean =
        lastHeartbeatAt <= 0L || now - lastHeartbeatAt >= HEARTBEAT_INTERVAL_MS

    /** The newest copy of the settings wins. A phone that never changed a setting never overwrites the cloud. */
    fun settingsAction(localUpdatedAt: Long, cloudUpdatedAt: Long?): SettingsAction = when {
        cloudUpdatedAt == null -> if (localUpdatedAt > 0L) SettingsAction.PUSH_LOCAL else SettingsAction.NONE
        cloudUpdatedAt > localUpdatedAt -> SettingsAction.APPLY_CLOUD
        cloudUpdatedAt < localUpdatedAt -> SettingsAction.PUSH_LOCAL
        else -> SettingsAction.NONE
    }

    /** Values are cut to what the cloud rules accept, so one odd file can never block the whole backup. */
    fun safeFileName(name: String): String = name.take(255)
    fun safeToolType(code: String): String = code.take(40)
    fun safePageCount(pages: Int): Int = pages.coerceIn(0, 5000)
    fun safeSize(bytes: Long): Long = bytes.coerceAtLeast(0L)
}
