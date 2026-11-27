package com.adeelit.pdf.core.pdf

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.io.File

class PdfSearchEngineTest {

    private val searchEngine = PdfSearchEngine()

    @Test
    fun search_nonExistentFile_returnsEmptyResults() = runBlocking {
        val nonExistentFile = File("non_existent_file.pdf")
        val result = searchEngine.search(nonExistentFile, "test")

        assertThat(result.matches).isEmpty()
        assertThat(result.isScannedPdf).isFalse()
    }

    @Test
    fun search_emptyQuery_returnsEmptyResults() = runBlocking {
        val dummyFile = File.createTempFile("test", ".pdf")
        dummyFile.deleteOnExit()

        val result = searchEngine.search(dummyFile, "")
        assertThat(result.matches).isEmpty()
    }
}
