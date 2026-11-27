package com.adeelit.pdf.core.pdf.params

import java.io.File

data class OcrParams(
    val jobId: String,
    val inputFile: File,
    val outputFile: File,
    val password: String? = null
)
