package com.adeelit.pdf.domain.model

import android.net.Uri

data class JobOutput(
    val jobId: String,
    val toolType: ToolType,
    val outputUri: Uri,
    val localFilePath: String,
    val outputFileName: String,
    val pageCount: Int,
    val fileSize: Long,
    val executionTimeMs: Long,
    val timestamp: Long = System.currentTimeMillis()
) {
    val formattedFileSize: String
        get() = when {
            fileSize < 1024 -> "$fileSize B"
            fileSize < 1024 * 1024 -> String.format("%.1f KB", fileSize / 1024.0)
            else -> String.format("%.1f MB", fileSize / (1024.0 * 1024.0))
        }
}
