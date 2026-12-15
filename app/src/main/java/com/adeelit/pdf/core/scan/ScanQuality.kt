package com.adeelit.pdf.core.scan

import kotlin.math.min

/** How sharp or small the scanned PDF should be. The page budget below always wins for long scans. */
enum class ScanQuality(
    val label: String,
    val description: String,
    val maxEdge: Int,
    val startJpegQuality: Int,
    val typicalPageBytes: Long
) {
    SMALL("Small", "Smallest files, good for sharing", 1400, 70, 120_000L),
    BALANCED("Balanced", "Recommended: sharp text, small files", 1754, 80, 250_000L),
    HIGH("High", "Sharpest text and pictures", 2200, 88, 450_000L);

    companion object {
        fun fromName(name: String?): ScanQuality = entries.firstOrNull { it.name == name } ?: BALANCED
    }
}

/**
 * Keeps a whole scan inside a size budget. A 200-page scan must not turn into a 300 MB file,
 * so the allowed size of each page shrinks as the page count grows.
 */
object ScanSizePlanner {
    /** Target upper limit for a finished PDF. */
    const val TOTAL_BUDGET_BYTES: Long = 90L * 1024 * 1024

    private const val BUDGET_SHARE = 0.9
    private const val MIN_PAGE_BYTES = 50_000L

    /** The most bytes one page may use for a scan of [pageCount] pages. */
    fun targetBytesPerPage(quality: ScanQuality, pageCount: Int): Long {
        val pages = pageCount.coerceAtLeast(1)
        val share = (TOTAL_BUDGET_BYTES * BUDGET_SHARE / pages).toLong()
        return min(quality.typicalPageBytes, share).coerceAtLeast(MIN_PAGE_BYTES)
    }

    /** Longest picture edge for a page; very long scans get a little less resolution too. */
    fun maxEdgeFor(quality: ScanQuality, pageCount: Int): Int = when {
        pageCount > 150 -> min(quality.maxEdge, 1500)
        pageCount > 80 -> min(quality.maxEdge, 1650)
        else -> quality.maxEdge
    }
}
