package com.adeelit.pdf.domain.model

import android.graphics.Bitmap
import android.net.Uri

data class PdfDocumentInfo(
    val uri: Uri,
    val fileName: String,
    val fileSize: Long,
    val pageCount: Int = 0,
    val isEncrypted: Boolean = false,
    val localCachePath: String? = null,
    val thumbnailBitmap: Bitmap? = null
) {
    val formattedFileSize: String
        get() = when {
            fileSize < 1024 -> "$fileSize B"
            fileSize < 1024 * 1024 -> String.format("%.1f KB", fileSize / 1024.0)
            else -> String.format("%.1f MB", fileSize / (1024.0 * 1024.0))
        }
}
