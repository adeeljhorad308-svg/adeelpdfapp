package com.adeelit.pdf.core.pdf

import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class PdfSearchMatch(
    val pageIndex: Int,
    val pageNumber: Int,
    val snippet: String,
    val matchStartInSnippet: Int
)

data class PdfSearchResult(
    val query: String,
    val matches: List<PdfSearchMatch>,
    val isScannedPdf: Boolean
)

@Singleton
class PdfSearchEngine @Inject constructor() {

    suspend fun search(
        file: File,
        query: String,
        password: String? = null
    ): PdfSearchResult = withContext(Dispatchers.IO) {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty() || !file.exists()) {
            return@withContext PdfSearchResult(query, emptyList(), false)
        }

        val doc: PDDocument = try {
            if (!password.isNullOrEmpty()) {
                PDDocument.load(file, password, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly())
            }
        } catch (e: Exception) {
            Timber.e(e, "Error loading document for text search")
            return@withContext PdfSearchResult(query, emptyList(), false)
        }

        try {
            val totalPages = doc.numberOfPages
            val matches = mutableListOf<PdfSearchMatch>()
            var totalExtractedTextLength = 0

            val stripper = PDFTextStripper()

            for (i in 0 until totalPages) {
                val pageNum = i + 1
                stripper.startPage = pageNum
                stripper.endPage = pageNum

                val pageText = stripper.getText(doc)
                totalExtractedTextLength += pageText.trim().length

                if (pageText.isNotBlank()) {
                    val lowerPageText = pageText.lowercase()
                    val lowerQuery = trimmedQuery.lowercase()

                    var startIndex = 0
                    while (true) {
                        val foundIndex = lowerPageText.indexOf(lowerQuery, startIndex)
                        if (foundIndex == -1) break

                        // Build snippet around the match
                        val snippetStart = (foundIndex - 25).coerceAtLeast(0)
                        val snippetEnd = (foundIndex + trimmedQuery.length + 25).coerceAtMost(pageText.length)
                        val rawSnippet = pageText.substring(snippetStart, snippetEnd).replace("\n", " ").trim()

                        val matchStartInSnippet = (foundIndex - snippetStart).coerceAtLeast(0)

                        matches.add(
                            PdfSearchMatch(
                                pageIndex = i,
                                pageNumber = pageNum,
                                snippet = rawSnippet,
                                matchStartInSnippet = matchStartInSnippet
                            )
                        )

                        startIndex = foundIndex + lowerQuery.length
                    }
                }
            }

            val isScanned = totalExtractedTextLength < 10

            PdfSearchResult(
                query = query,
                matches = matches,
                isScannedPdf = isScanned
            )
        } finally {
            try {
                doc.close()
            } catch (e: Exception) {
                Timber.w(e, "Error closing document after search")
            }
        }
    }
}
