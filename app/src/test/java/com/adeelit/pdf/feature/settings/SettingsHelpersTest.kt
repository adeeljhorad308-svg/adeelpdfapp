package com.adeelit.pdf.feature.settings

import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsHelpersTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun `backup age is easy to read`() {
        val now = 10_000_000_000L
        assertThat(SettingsViewModel.ageText(now - 5_000L, now)).isEqualTo("just now")
        assertThat(SettingsViewModel.ageText(now - 5 * 60_000L, now)).isEqualTo("5 min ago")
        assertThat(SettingsViewModel.ageText(now - 3 * 3_600_000L, now)).isEqualTo("3 h ago")
        assertThat(SettingsViewModel.ageText(now + 5_000L, now)).isEqualTo("just now")
    }

    @Test
    fun `status text follows the backup phase`() {
        val now = 1_000_000L
        assertThat(SettingsViewModel.backupStatusText(BackupPhase.SIGNED_OUT, 0L, now)).contains("Sign in")
        assertThat(SettingsViewModel.backupStatusText(BackupPhase.RUNNING, 0L, now)).contains("Backing up")
        assertThat(SettingsViewModel.backupStatusText(BackupPhase.FAILED, 0L, now)).contains("failed")
        assertThat(SettingsViewModel.backupStatusText(BackupPhase.NEVER, 0L, now)).isEqualTo("Not backed up yet")
        assertThat(SettingsViewModel.backupStatusText(BackupPhase.UP_TO_DATE, now - 120_000L, now)).isEqualTo("Last backup: 2 min ago")
    }

    @Test
    fun `clearing temporary files keeps work of a task that just started`() {
        val cache = temp.newFolder("cache")
        val now = 100_000_000L
        File(cache, "thumbs").apply { mkdirs(); File(this, "a.png").writeText("x") }
        val oldJob = File(cache, "work/old").apply { mkdirs(); File(this, "in.pdf").writeText("x"); setLastModified(now - 3_600_000L) }
        val newJob = File(cache, "work/new").apply { mkdirs(); File(this, "in.pdf").writeText("x"); setLastModified(now - 60_000L) }

        SettingsViewModel.clearTemporaryFiles(cache, now)

        assertThat(File(cache, "thumbs").exists()).isFalse()
        assertThat(oldJob.exists()).isFalse()
        assertThat(newJob.exists()).isTrue()
    }

    @Test
    fun `megabytes are shown with one decimal`() {
        assertThat(SettingsViewModel.formatMegabytes(5L * 1024 * 1024 + 512 * 1024)).isEqualTo("5.5 MB")
    }
}
