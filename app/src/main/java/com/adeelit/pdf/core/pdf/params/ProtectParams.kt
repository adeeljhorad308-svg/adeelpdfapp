package com.adeelit.pdf.core.pdf.params

import java.io.File

data class ProtectParams(
    val jobId: String,
    val inputFile: File,
    val outputFile: File,
    val ownerPassword: String,
    val userPassword: String,
    val allowPrinting: Boolean = true,
    val allowExtraction: Boolean = true,
    val password: String? = null
)
