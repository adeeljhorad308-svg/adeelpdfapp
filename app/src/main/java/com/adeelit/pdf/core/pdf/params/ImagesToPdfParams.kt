package com.adeelit.pdf.core.pdf.params

import java.io.File

data class ImagesToPdfParams(
    val jobId: String,
    val imageFiles: List<File>,
    val outputFile: File,
    val quality: Int = 85
)
