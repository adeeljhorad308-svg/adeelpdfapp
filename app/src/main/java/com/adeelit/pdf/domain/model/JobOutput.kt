package com.adeelit.pdf.domain.model

import android.net.Uri

data class JobOutput(
    val jobId: String,
    val toolType: ToolType,
    val outputUri: Uri,
    val outputUris: List<Uri> = emptyList(),
    val localFilePath: String,
    val outputFileName: String,
    val pageCount: Int,
    val fileSize: Long,
    val executionTimeMs: Long,
    val originalFileSize: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
) {
    val formattedFileSize: String
        get() = com.adeelit.pdf.core.common.formatFileSize(fileSize)

    val savedPercent: Int
        get() = if (originalFileSize > fileSize && originalFileSize > 0) {
            (((originalFileSize - fileSize) * 100) / originalFileSize).toInt()
        } else 0

    val summaryText: String
        get() = if (originalFileSize > 0) {
            val originalFormatted = com.adeelit.pdf.core.common.formatFileSize(originalFileSize)
            if (fileSize < originalFileSize) {
                "$originalFormatted → $formattedFileSize · $savedPercent% smaller"
            } else {
                "This file is already as small as it can get"
            }
        } else {
            "Saved in Documents/Adeel PDF/"
        }
}
