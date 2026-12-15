package com.adeelit.pdf.data.repository

import com.adeelit.pdf.data.repository.CloudSyncPlanner.RemoteEntry
import com.adeelit.pdf.data.repository.CloudSyncPlanner.SettingsAction
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CloudSyncPlannerTest {

    private fun entry(id: String, name: String = "$id.pdf", deleted: Boolean = false) = RemoteEntry(
        id = id, fileName = name, toolType = "scan", pageCount = 1, sizeBytes = 100, createdAt = 1L, deleted = deleted
    )

    @Test
    fun `new entries from the cloud are imported`() {
        val result = CloudSyncPlanner.entriesToImport(listOf(entry("a"), entry("b")), localIds = setOf("a"), blockedIds = emptySet())
        assertThat(result.map { it.id }).containsExactly("b")
    }

    @Test
    fun `entries deleted in the cloud are not imported`() {
        val result = CloudSyncPlanner.entriesToImport(listOf(entry("a", deleted = true)), emptySet(), emptySet())
        assertThat(result).isEmpty()
    }

    @Test
    fun `a file the person removed on this phone does not come back from the cloud`() {
        // It sits in Recently Deleted, or was cleaned up and is waiting to be marked as deleted.
        val result = CloudSyncPlanner.entriesToImport(listOf(entry("trashed"), entry("cleaned"), entry("kept")), emptySet(), setOf("trashed", "cleaned"))
        assertThat(result.map { it.id }).containsExactly("kept")
    }

    @Test
    fun `two files with the same name but different ids are both kept`() {
        val result = CloudSyncPlanner.entriesToImport(
            listOf(entry("x1", "Scanned_1.pdf"), entry("x2", "Scanned_1.pdf")),
            localIds = emptySet(),
            blockedIds = emptySet()
        )
        assertThat(result).hasSize(2)
    }

    @Test
    fun `entries without a name are ignored`() {
        assertThat(CloudSyncPlanner.entriesToImport(listOf(entry("a", name = " ")), emptySet(), emptySet())).isEmpty()
    }

    @Test
    fun `first sync downloads everything and later syncs go slightly back in time`() {
        assertThat(CloudSyncPlanner.pullFrom(0L)).isEqualTo(0L)
        assertThat(CloudSyncPlanner.pullFrom(1_000_000L)).isEqualTo(1_000_000L - CloudSyncPlanner.PULL_OVERLAP_MS)
        assertThat(CloudSyncPlanner.pullFrom(5L)).isEqualTo(0L)
    }

    @Test
    fun `profile and device refresh is due only twice a day`() {
        val now = 100L * 60 * 60 * 1000
        assertThat(CloudSyncPlanner.heartbeatDue(now, 0L)).isTrue()
        assertThat(CloudSyncPlanner.heartbeatDue(now, now - 11L * 60 * 60 * 1000)).isFalse()
        assertThat(CloudSyncPlanner.heartbeatDue(now, now - 13L * 60 * 60 * 1000)).isTrue()
    }

    @Test
    fun `newest settings win and an untouched phone never overwrites the cloud`() {
        assertThat(CloudSyncPlanner.settingsAction(localUpdatedAt = 0L, cloudUpdatedAt = null)).isEqualTo(SettingsAction.NONE)
        assertThat(CloudSyncPlanner.settingsAction(localUpdatedAt = 5L, cloudUpdatedAt = null)).isEqualTo(SettingsAction.PUSH_LOCAL)
        assertThat(CloudSyncPlanner.settingsAction(localUpdatedAt = 0L, cloudUpdatedAt = 9L)).isEqualTo(SettingsAction.APPLY_CLOUD)
        assertThat(CloudSyncPlanner.settingsAction(localUpdatedAt = 10L, cloudUpdatedAt = 9L)).isEqualTo(SettingsAction.PUSH_LOCAL)
        assertThat(CloudSyncPlanner.settingsAction(localUpdatedAt = 9L, cloudUpdatedAt = 9L)).isEqualTo(SettingsAction.NONE)
    }

    @Test
    fun `values are cut to what the cloud rules accept`() {
        assertThat(CloudSyncPlanner.safeFileName("a".repeat(400))).hasLength(255)
        assertThat(CloudSyncPlanner.safeToolType("t".repeat(99))).hasLength(40)
        assertThat(CloudSyncPlanner.safePageCount(9000)).isEqualTo(5000)
        assertThat(CloudSyncPlanner.safePageCount(-1)).isEqualTo(0)
        assertThat(CloudSyncPlanner.safeSize(-5L)).isEqualTo(0L)
    }
}
