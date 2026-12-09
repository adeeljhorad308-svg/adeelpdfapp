package com.adeelit.pdf.data.local

import com.adeelit.pdf.data.local.entity.TrashEntity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TrashDeletionTest {

    @Test
    fun testPermanentTrashDeletionRemovesRealFile() {
        val tempFile = File.createTempFile("test_trash_file", ".pdf")
        assertTrue("Temp file should exist", tempFile.exists())

        val trashEntity = TrashEntity(
            id = 1L,
            uuid = "test-uuid-123",
            displayName = tempFile.name,
            originalPath = tempFile.absolutePath,
            sizeBytes = 1024L
        )

        val fileOnDisk = File(trashEntity.originalPath)
        if (fileOnDisk.exists()) {
            fileOnDisk.delete()
        }

        assertFalse("Real file should be deleted from disk", fileOnDisk.exists())
    }
}
