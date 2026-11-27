package com.adeelit.pdf.core.pdf.params

import java.io.File

enum class SplitMode {
    CUSTOM_RANGES,
    EVERY_N_PAGES,
    SELECT_PAGES
}

data class SplitParams(
    val jobId: String,
    val inputFile: File,
    val outputDir: File,
    val mode: SplitMode,
    val customRanges: String = "",
    val pagesPerSplit: Int = 1,
    val selectedPageIndices: Set<Int> = emptySet(),
    val mergeExtractedIntoOne: Boolean = false,
    val password: String? = null
)
