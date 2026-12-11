package com.adeelit.pdf.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.CropOriginal
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.ShortText
import com.adeelit.pdf.R

object ToolCatalog {

    val ROTATE = ToolItem(
        id = "rotate",
        nameResId = R.string.tool_rotate_name,
        descriptionResId = R.string.tool_rotate_desc,
        icon = Icons.Default.RotateRight,
        category = ToolCategory.ORGANIZE,
        keywords = listOf("rotate", "turn", "orientation", "ghumana", "ghumayein", "daina", "baina", "روٹیٹ", "گھمائیں"),
        isAvailable = true
    )

    val MERGE = ToolItem(
        id = "merge",
        nameResId = R.string.tool_merge_name,
        descriptionResId = R.string.tool_merge_desc,
        icon = Icons.Default.MergeType,
        category = ToolCategory.ORGANIZE,
        keywords = listOf("merge", "combine", "join", "jorna", "milan", "milana", "ایکجا", "جوڑنا", "ملانا"),
        isAvailable = true
    )

    val SPLIT = ToolItem(
        id = "split",
        nameResId = R.string.tool_split_name,
        descriptionResId = R.string.tool_split_desc,
        icon = Icons.AutoMirrored.Filled.CallSplit,
        category = ToolCategory.ORGANIZE,
        keywords = listOf("split", "separate", "extract", "todna", "alag", "تقسیم", "الگ", "توڑنا"),
        isAvailable = true
    )

    val COMPRESS = ToolItem(
        id = "compress",
        nameResId = R.string.tool_compress_name,
        descriptionResId = R.string.tool_compress_desc,
        icon = Icons.Default.Compress,
        category = ToolCategory.OPTIMIZE,
        keywords = listOf("compress", "reduce", "shrink", "chota", "size", "کم", "چھوٹا", "سائز"),
        isAvailable = true
    )

    val IMAGES_TO_PDF = ToolItem(
        id = "images_to_pdf",
        nameResId = R.string.tool_images_to_pdf_name,
        descriptionResId = R.string.tool_images_to_pdf_desc,
        icon = Icons.Default.Collections,
        category = ToolCategory.CONVERT,
        keywords = listOf("image", "jpg", "png", "heic", "photo", "tasweer", "تصویر", "تصاویر", "فوٹو"),
        isAvailable = true
    )

    val SCAN = ToolItem(
        id = "scan",
        nameResId = R.string.tool_scan_name,
        descriptionResId = R.string.tool_scan_desc,
        icon = Icons.Default.QrCodeScanner,
        category = ToolCategory.CONVERT,
        keywords = listOf("scan", "camera", "scanner", "escan", "eskan", "اسکین", "کیمرہ"),
        isAvailable = true
    )

    val PDF_TO_IMAGES = ToolItem(
        id = "pdf_to_images",
        nameResId = R.string.tool_pdf_to_images_name,
        descriptionResId = R.string.tool_pdf_to_images_desc,
        icon = Icons.Default.CropOriginal,
        category = ToolCategory.CONVERT,
        keywords = listOf("pdf to image", "export image", "jpg", "png", "پی ڈی ایف سے تصویر"),
        isAvailable = true
    )

    val ORGANIZE = ToolItem(
        id = "organize",
        nameResId = R.string.tool_organize_name,
        descriptionResId = R.string.tool_organize_desc,
        icon = Icons.Default.Reorder,
        category = ToolCategory.ORGANIZE,
        keywords = listOf("organize", "reorder", "delete page", "tartheeb", "tartib", "ترتیب"),
        isAvailable = true
    )

    val PROTECT = ToolItem(
        id = "protect",
        nameResId = R.string.tool_protect_name,
        descriptionResId = R.string.tool_protect_desc,
        icon = Icons.Default.Lock,
        category = ToolCategory.SECURITY,
        keywords = listOf("protect", "password", "encrypt", "lock", "passcode", "پاس ورڈ", "محفوظ"),
        isAvailable = true
    )

    val UNLOCK = ToolItem(
        id = "unlock",
        nameResId = R.string.tool_unlock_name,
        descriptionResId = R.string.tool_unlock_desc,
        icon = Icons.Default.LockOpen,
        category = ToolCategory.SECURITY,
        keywords = listOf("unlock", "remove password", "decrypt", "پاس ورڈ ہٹائیں"),
        isAvailable = true
    )

    val WATERMARK = ToolItem(
        id = "watermark",
        nameResId = R.string.tool_watermark_name,
        descriptionResId = R.string.tool_watermark_desc,
        icon = Icons.Default.BrandingWatermark,
        category = ToolCategory.EDIT,
        keywords = listOf("watermark", "stamp", "logo text", "نشان", "واٹرمارک"),
        isAvailable = true
    )

    val PAGE_NUMBERS = ToolItem(
        id = "page_numbers",
        nameResId = R.string.tool_page_numbers_name,
        descriptionResId = R.string.tool_page_numbers_desc,
        icon = Icons.Default.FormatListNumbered,
        category = ToolCategory.EDIT,
        keywords = listOf("page number", "numbering", "footer", "صفحہ نمبر", "نمبر شمار"),
        isAvailable = true
    )

    val SIGN = ToolItem(
        id = "sign",
        nameResId = R.string.tool_sign_name,
        descriptionResId = R.string.tool_sign_desc,
        icon = Icons.Default.Draw,
        category = ToolCategory.EDIT,
        keywords = listOf("sign", "signature", "draw", "dastakhat", "دستخط"),
        isAvailable = true
    )

    val OCR = ToolItem(
        id = "ocr",
        nameResId = R.string.tool_ocr_name,
        descriptionResId = R.string.tool_ocr_desc,
        icon = Icons.Default.ShortText,
        category = ToolCategory.EDIT,
        keywords = listOf("ocr", "extract text", "read text", "matan", "متن"),
        isAvailable = true
    )

    val VIEWER = ToolItem(
        id = "viewer",
        nameResId = R.string.tool_viewer_name,
        descriptionResId = R.string.tool_viewer_desc,
        icon = Icons.Default.PictureAsPdf,
        category = ToolCategory.POPULAR,
        keywords = listOf("view", "read", "open", "dekhna", "پڑھیں", "دیکھیں"),
        isAvailable = true
    )

    val ALL_TOOLS = listOf(
        ROTATE,
        MERGE,
        SPLIT,
        COMPRESS,
        IMAGES_TO_PDF,
        SCAN,
        PDF_TO_IMAGES,
        ORGANIZE,
        PROTECT,
        UNLOCK,
        WATERMARK,
        PAGE_NUMBERS,
        SIGN,
        OCR,
        VIEWER
    )

    /**
     * Search tools using query matched against name, description, category, and English / Roman Urdu keywords.
     */
    fun searchTools(query: String, isDebug: Boolean = true): List<ToolItem> {
        val trimmed = query.trim().lowercase()
        val toolsToFilter = if (isDebug) ALL_TOOLS else ALL_TOOLS.filter { it.isAvailable }

        if (trimmed.isEmpty()) return toolsToFilter

        return toolsToFilter.filter { tool ->
            tool.keywords.any { it.lowercase().contains(trimmed) } ||
                    tool.id.lowercase().contains(trimmed)
        }
    }
}
