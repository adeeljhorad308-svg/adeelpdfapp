package com.adeelit.pdf.core.files

import android.content.ContentResolver
import android.content.Context
import android.database.MatrixCursor
import android.net.Uri
import android.provider.OpenableColumns
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class FileAvailabilityCheckerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val context: Context = mockk()
    private val contentResolver: ContentResolver = mockk()
    private lateinit var checker: FileAvailabilityChecker

    @Before
    fun setUp() {
        every { context.contentResolver } returns contentResolver
        checker = FileAvailabilityChecker(context)
    }

    @Test
    fun testExistingAbsolutePathReturnsTrue() {
        val tempFile = tempFolder.newFile("test_file.pdf")
        val exists = checker.computeExists(tempFile.absolutePath, null)
        assertTrue("Existing absolute path should return true", exists)
    }

    @Test
    fun testMissingAbsolutePathReturnsFalse() {
        val nonExistingPath = File(tempFolder.root, "non_existing.pdf").absolutePath
        val exists = checker.computeExists(nonExistingPath, null)
        assertFalse("Non-existing absolute path should return false", exists)
    }

    @Test
    fun testRelativePathWithoutValidUriReturnsFalse() {
        val relativePath = "Documents/Adeel PDF/test.pdf"
        val exists = checker.computeExists(relativePath, null)
        assertFalse("Relative path without URI should never be treated as File and returns false", exists)
    }

    @Test
    fun testExistingContentUriReturnsTrue() {
        val contentUriStr = "content://media/external/file/100"
        val contentUri = Uri.parse(contentUriStr)
        val cursor = MatrixCursor(arrayOf(OpenableColumns.SIZE))
        cursor.addRow(arrayOf(1024L))

        every {
            contentResolver.query(
                contentUri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )
        } returns cursor

        val exists = checker.computeExists("Documents/Adeel PDF/test.pdf", contentUriStr)
        assertTrue("Existing content URI should return true", exists)
    }

    @Test
    fun testMissingContentUriReturnsFalse() {
        val contentUriStr = "content://media/external/file/999"
        val contentUri = Uri.parse(contentUriStr)
        val cursor = MatrixCursor(arrayOf(OpenableColumns.SIZE))

        every {
            contentResolver.query(
                contentUri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )
        } returns cursor

        val exists = checker.computeExists("Documents/Adeel PDF/test.pdf", contentUriStr)
        assertFalse("Empty cursor for content URI should return false", exists)
    }

    @Test
    fun testContentUriThrowsSecurityExceptionReturnsFalse() {
        val contentUriStr = "content://media/external/file/403"
        val contentUri = Uri.parse(contentUriStr)

        every {
            contentResolver.query(
                contentUri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )
        } throws SecurityException("Permission denied")

        val exists = checker.computeExists("Documents/Adeel PDF/test.pdf", contentUriStr)
        assertFalse("SecurityException during query should return false", exists)
    }
}
