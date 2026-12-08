package com.adeelit.pdf.core.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class LocalBackupManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun validateAndExtractZip_validZip_extractsSuccessfully() {
        val destDir = tempFolder.newFolder("dest_valid")
        val baos = ByteArrayOutputStream()

        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("version.json"))
            zos.write("""{"version": 1}""".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("adeel_pdf_database.db"))
            zos.write("dummy db bytes".toByteArray())
            zos.closeEntry()
        }

        val bais = ByteArrayInputStream(baos.toByteArray())
        LocalBackupManager.validateAndExtractZip(bais, destDir)

        val dbFile = File(destDir, "adeel_pdf_database.db")
        assertTrue("Extracted db file should exist", dbFile.exists())
        assertEquals("dummy db bytes", dbFile.readText())
    }

    @Test
    fun validateAndExtractZip_pathTraversalZip_throwsSecurityException() {
        val destDir = tempFolder.newFolder("dest_invalid")
        val baos = ByteArrayOutputStream()

        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("../malicious.txt"))
            zos.write("malicious payload".toByteArray())
            zos.closeEntry()
        }

        val bais = ByteArrayInputStream(baos.toByteArray())
        try {
            LocalBackupManager.validateAndExtractZip(bais, destDir)
            fail("Expected SecurityException for path traversal ZIP entry")
        } catch (e: SecurityException) {
            assertTrue(e.message?.contains("Path traversal attempt") == true)
        }
    }
}
