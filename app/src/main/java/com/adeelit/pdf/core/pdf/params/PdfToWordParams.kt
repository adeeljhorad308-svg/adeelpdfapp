package com.adeelit.pdf.core.pdf.params

import java.io.File

data class PdfToWordParams(
    val jobId: String,
    val inputFile: File,
    val outputFile: File,
    val password: String? = null
)
