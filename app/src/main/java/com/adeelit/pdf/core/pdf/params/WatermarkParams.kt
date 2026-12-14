package com.adeelit.pdf.core.pdf.params

import java.io.File

data class WatermarkParams(
    val jobId: String = "watermark_${System.currentTimeMillis()}",
    val inputFile: File,
    val outputFile: File,
    val text: String = "CONFIDENTIAL",
    val fontSize: Float = 48f,
    val opacity: Float = 0.3f,
    val rotationAngleDegrees: Float = 45f,
    val password: String? = null
)
