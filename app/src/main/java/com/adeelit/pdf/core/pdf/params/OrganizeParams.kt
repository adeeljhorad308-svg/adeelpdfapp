package com.adeelit.pdf.core.pdf.params

import java.io.File

data class OrganizeParams(
    val jobId: String,
    val inputFile: File,
    val outputFile: File,
    val pageOrder: List<Int>,
    val rotations: Map<Int, Int> = emptyMap(),
    val password: String? = null
)
