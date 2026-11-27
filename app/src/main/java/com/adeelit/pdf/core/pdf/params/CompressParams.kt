package com.adeelit.pdf.core.pdf.params

import java.io.File

enum class CompressionLevel(val dpi: Int, val quality: Float, val label: String) {
    LIGHT(200, 0.85f, "Light (Best quality)"),
    RECOMMENDED(150, 0.70f, "Recommended"),
    STRONG(110, 0.55f, "Strong (Smallest size)"),
    EXTREME(100, 0.50f, "Extreme (Rasterize pages)")
}

data class CompressParams(
    val jobId: String,
    val inputFile: File,
    val outputFile: File,
    val level: CompressionLevel,
    val password: String? = null
)
