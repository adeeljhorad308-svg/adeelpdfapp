package com.adeelit.pdf.core.pdf.params

import java.io.File

data class MergeParams(
    val jobId: String,
    val inputFiles: List<File>,
    val outputFile: File,
    val passwords: Map<Int, String>? = null
)
