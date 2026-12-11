package com.adeelit.pdf.core.files

import com.adeelit.pdf.domain.model.ToolType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileNameGenerator {

    fun generateName(originalName: String, toolType: ToolType, pageNumber: Int? = null, customExtension: String? = null): String {
        val baseName = originalName.substringBeforeLast(".").ifEmpty { "document" }
        val dateFormat = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
        val timestamp = dateFormat.format(Date())
        val ext = customExtension ?: when (toolType) {
            ToolType.OCR -> "txt"
            ToolType.PDF_TO_WORD -> "docx"
            ToolType.PDF_TO_IMAGES -> "jpg"
            else -> "pdf"
        }
        return if (toolType == ToolType.PDF_TO_IMAGES && pageNumber != null) {
            "${baseName}_page_${pageNumber}_$timestamp.$ext"
        } else {
            "${baseName}_${toolType.code}_$timestamp.$ext"
        }
    }

    fun addCollisionSuffix(fileName: String, existingNames: List<String>): String {
        if (!existingNames.contains(fileName)) return fileName

        val nameWithoutExt = fileName.substringBeforeLast(".")
        val ext = fileName.substringAfterLast(".", "pdf")

        var index = 1
        var candidate: String
        do {
            candidate = "${nameWithoutExt}_($index).$ext"
            index++
        } while (existingNames.contains(candidate))

        return candidate
    }
}
