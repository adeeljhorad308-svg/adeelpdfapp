package com.adeelit.pdf.core.pdf.params

import java.io.File

data class PdfToImagesParams(
    val jobId: String,
    val inputFile: File,
    val outputDir: File,
    val format: String = "jpg",
    val quality: Int = 85,
    val password: String? = null,
    val originalFileName: String = "document",
    /** Zero-based pages to export; null exports every page. */
    val selectedPages: Set<Int>? = null
)
