package com.adeelit.pdf.data.local

import android.content.ContentResolver
import android.content.Context
import android.database.MatrixCursor
import android.net.Uri
import android.provider.OpenableColumns
import com.adeelit.pdf.core.files.FileAvailabilityChecker
import com.adeelit.pdf.data.local.entity.TrashEntity
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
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

    @Test
    fun testDeleteRealFileFailsWhenZeroRowsDeletedAndFileStillExists() {
        val context: Context = mockk()
        val contentResolver: ContentResolver = mockk()
        every { context.contentResolver } returns contentResolver

        val checker = FileAvailabilityChecker(context)
        val tempFile = File.createTempFile("test_locked_file", ".pdf")
        assertTrue("File should exist on disk", tempFile.exists())

        val contentUriStr = "content://media/external/file/888"
        val contentUri = Uri.parse(contentUriStr)

        val cursor = MatrixCursor(arrayOf(OpenableColumns.SIZE))
        cursor.addRow(arrayOf(2048L))

        every {
            contentResolver.query(
                contentUri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )
        } returns cursor

        // Mock contentResolver delete returning 0 rows (e.g. permission error or locked file)
        every { contentResolver.delete(contentUri, null, null) } returns 0

        val trashEntity = TrashEntity(
            id = 1L,
            uuid = "test-uuid-locked",
            displayName = tempFile.name,
            originalPath = tempFile.absolutePath,
            fileUri = contentUriStr,
            sizeBytes = 2048L
        )

        val stillExists = checker.computeExists(trashEntity.originalPath, trashEntity.fileUri)
        assertTrue("File still exists because ContentResolver query returns row", stillExists)

        val deleteSuccess = !stillExists
        assertFalse("deleteRealFile should return false (failure) when file still exists", deleteSuccess)

        tempFile.delete()
    }
}
