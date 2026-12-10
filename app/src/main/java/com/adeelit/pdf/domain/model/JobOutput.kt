package com.adeelit.pdf.domain.model

import android.net.Uri
import java.util.Locale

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
        get() = formatBytes(fileSize)

    val savedPercent: Int
        get() = if (originalFileSize > fileSize && originalFileSize > 0) {
            (((originalFileSize - fileSize) * 100) / originalFileSize).toInt()
        } else 0

    val summaryText: String
        get() = if (originalFileSize > 0) {
            val originalFormatted = formatBytes(originalFileSize)
            if (fileSize < originalFileSize) {
                "$originalFormatted → $formattedFileSize · $savedPercent% smaller"
            } else {
                "This PDF is already optimized ($formattedFileSize)"
            }
        } else {
            "Saved in Documents/Adeel PDF/"
        }

    private fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }
}
