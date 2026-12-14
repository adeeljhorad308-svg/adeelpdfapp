package com.adeelit.pdf.domain.model

import com.adeelit.pdf.R

object ToolCatalog {

    val ROTATE = ToolItem(
        id = "rotate",
        nameResId = R.string.tool_rotate_name,
        descriptionResId = R.string.tool_rotate_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_rotate_right,
        category = ToolCategory.ORGANIZE,
        keywords = listOf("rotate", "turn", "orientation", "ghumana", "ghumayein", "daina", "baina", "روٹیٹ", "گھمائیں"),
        isAvailable = true
    )

    val MERGE = ToolItem(
        id = "merge",
        nameResId = R.string.tool_merge_name,
        descriptionResId = R.string.tool_merge_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_merge,
        category = ToolCategory.ORGANIZE,
        keywords = listOf("merge", "combine", "join", "jorna", "milan", "milana", "ایکجا", "جوڑنا", "ملانا"),
        isAvailable = true
    )

    val SPLIT = ToolItem(
        id = "split",
        nameResId = R.string.tool_split_name,
        descriptionResId = R.string.tool_split_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_call_split,
        category = ToolCategory.ORGANIZE,
        keywords = listOf("split", "separate", "extract", "todna", "alag", "تقسیم", "الگ", "توڑنا"),
        isAvailable = true
    )

    val COMPRESS = ToolItem(
        id = "compress",
        nameResId = R.string.tool_compress_name,
        descriptionResId = R.string.tool_compress_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_compress,
        category = ToolCategory.OPTIMIZE,
        keywords = listOf("compress", "reduce", "shrink", "chota", "size", "کم", "چھوٹا", "سائز"),
        isAvailable = true
    )

    val IMAGES_TO_PDF = ToolItem(
        id = "images_to_pdf",
        nameResId = R.string.tool_images_to_pdf_name,
        descriptionResId = R.string.tool_images_to_pdf_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_add_photo_alternate,
        category = ToolCategory.CONVERT,
        keywords = listOf("image", "jpg", "png", "heic", "photo", "tasweer", "تصویر", "تصاویر", "فوٹو"),
        isAvailable = true
    )

    val SCAN = ToolItem(
        id = "scan",
        nameResId = R.string.tool_scan_name,
        descriptionResId = R.string.tool_scan_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_document_scanner,
        category = ToolCategory.CONVERT,
        keywords = listOf("scan", "camera", "scanner", "escan", "eskan", "اسکین", "کیمرہ"),
        isAvailable = true
    )

    val PDF_TO_IMAGES = ToolItem(
        id = "pdf_to_images",
        nameResId = R.string.tool_pdf_to_images_name,
        descriptionResId = R.string.tool_pdf_to_images_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_imagesmode,
        category = ToolCategory.CONVERT,
        keywords = listOf("pdf to image", "export image", "jpg", "png", "پی ڈی ایف سے تصویر"),
        isAvailable = true
    )

    val ORGANIZE = ToolItem(
        id = "organize",
        nameResId = R.string.tool_organize_name,
        descriptionResId = R.string.tool_organize_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_reorder,
        category = ToolCategory.ORGANIZE,
        keywords = listOf("organize", "reorder", "delete page", "tartheeb", "tartib", "ترتیب"),
        isAvailable = true
    )

    val PROTECT = ToolItem(
        id = "protect",
        nameResId = R.string.tool_protect_name,
        descriptionResId = R.string.tool_protect_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_lock,
        category = ToolCategory.SECURITY,
        keywords = listOf("protect", "password", "encrypt", "lock", "passcode", "پاس ورڈ", "محفوظ"),
        isAvailable = true
    )

    val UNLOCK = ToolItem(
        id = "unlock",
        nameResId = R.string.tool_unlock_name,
        descriptionResId = R.string.tool_unlock_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_lock_open,
        category = ToolCategory.SECURITY,
        keywords = listOf("unlock", "remove password", "decrypt", "پاس ورڈ ہٹائیں"),
        isAvailable = true
    )

    val WATERMARK = ToolItem(
        id = "watermark",
        nameResId = R.string.tool_watermark_name,
        descriptionResId = R.string.tool_watermark_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_branding_watermark,
        category = ToolCategory.EDIT,
        keywords = listOf("watermark", "stamp", "logo text", "نشان", "واٹرمارک"),
        isAvailable = true
    )

    val PAGE_NUMBERS = ToolItem(
        id = "page_numbers",
        nameResId = R.string.tool_page_numbers_name,
        descriptionResId = R.string.tool_page_numbers_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_pin,
        category = ToolCategory.EDIT,
        keywords = listOf("page number", "numbering", "footer", "صفحہ نمبر", "نمبر شمار"),
        isAvailable = true
    )

    val SIGN = ToolItem(
        id = "sign",
        nameResId = R.string.tool_sign_name,
        descriptionResId = R.string.tool_sign_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_signature,
        category = ToolCategory.EDIT,
        keywords = listOf("sign", "signature", "draw", "dastakhat", "دستخط"),
        isAvailable = true
    )

    val OCR = ToolItem(
        id = "ocr",
        nameResId = R.string.tool_ocr_name,
        descriptionResId = R.string.tool_ocr_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_text_snippet,
        category = ToolCategory.EDIT,
        keywords = listOf("ocr", "extract text", "read text", "matan", "متن"),
        isAvailable = true
    )

    val PDF_TO_WORD = ToolItem(
        id = "pdf_to_word",
        nameResId = R.string.tool_pdf_to_word_name,
        descriptionResId = R.string.tool_pdf_to_word_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_description,
        category = ToolCategory.CONVERT,
        keywords = listOf("word", "docx", "doc", "pdf to doc", "convert to word", "editable", "ورڈ"),
        isAvailable = true
    )

    val VIEWER = ToolItem(
        id = "viewer",
        nameResId = R.string.tool_viewer_name,
        descriptionResId = R.string.tool_viewer_desc,
        icon = com.adeelit.pdf.R.drawable.ic_sym_picture_as_pdf,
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
        PDF_TO_WORD,
        VIEWER
    )

    /**
     * Tools shown as tiles on Home, grouped. Scan and Open PDF are the two big actions at the top,
     * so SCAN and VIEWER are not repeated as tiles (they stay searchable).
     */
    val HOME_GROUPS: List<Pair<Int, List<ToolItem>>> = listOf(
        R.string.group_edit_pages to listOf(ROTATE, ORGANIZE, SPLIT, MERGE),
        R.string.group_convert to listOf(IMAGES_TO_PDF, PDF_TO_IMAGES, PDF_TO_WORD, OCR),
        R.string.group_protect_sign to listOf(PROTECT, UNLOCK, SIGN, WATERMARK),
        R.string.group_improve to listOf(COMPRESS, PAGE_NUMBERS)
    )

    /** English names and descriptions (same text as strings.xml) used only for matching a typed query. */
    private val SEARCH_TEXT: Map<String, String> = mapOf(
        "rotate" to "Rotate PDF Rotate PDF pages left, right or upside down",
        "merge" to "Merge PDF Combine multiple PDFs into one document",
        "split" to "Split PDF Extract pages or split into multiple files",
        "compress" to "Compress PDF Reduce PDF file size while keeping quality",
        "images_to_pdf" to "Images to PDF Convert JPG, PNG, HEIC images to PDF",
        "scan" to "Scan to PDF Scan Document Scan documents using phone camera",
        "pdf_to_images" to "PDF to Images Extract pages as high quality images",
        "organize" to "Organize Pages Reorder, rotate, duplicate or delete pages",
        "protect" to "Protect PDF Encrypt PDF with password and permissions",
        "unlock" to "Unlock PDF Remove password protection from PDF",
        "watermark" to "Watermark PDF Add text or image watermark",
        "page_numbers" to "Page Numbers Add customizable page numbering",
        "sign" to "Sign PDF Draw, type or import signature",
        "ocr" to "Extract Text (OCR) Extract text from scanned PDFs",
        "pdf_to_word" to "PDF to Word Convert a PDF to an editable Word document",
        "viewer" to "PDF Viewer Open PDF Read, zoom and search PDFs"
    )

    private fun searchableText(tool: ToolItem): String =
        (SEARCH_TEXT[tool.id].orEmpty() + " " + tool.id.replace('_', ' ') + " " + tool.keywords.joinToString(" "))
            .lowercase()

    /**
     * Search tools. The query is trimmed and case-insensitive; every word of the query must appear
     * somewhere in the tool's English name, description, id or keywords (English and Roman Urdu), in any order.
     * Tools whose name contains the whole query come first.
     */
    fun searchTools(query: String, isDebug: Boolean = true): List<ToolItem> {
        val trimmed = query.trim().lowercase().replace(Regex("\\s+"), " ")
        val toolsToFilter = if (isDebug) ALL_TOOLS else ALL_TOOLS.filter { it.isAvailable }

        if (trimmed.isEmpty()) return toolsToFilter

        val tokens = trimmed.split(' ').filter { it.isNotEmpty() }
        return toolsToFilter
            .filter { tool ->
                val text = searchableText(tool)
                tokens.all { text.contains(it) }
            }
            .sortedBy { tool ->
                val name = SEARCH_TEXT[tool.id].orEmpty().lowercase()
                val words = searchableText(tool).split(Regex("[^\\p{L}\\p{N}]+"))
                when {
                    name.startsWith(trimmed) -> 0
                    // Every typed word starts a word of the tool ("word" -> "PDF to Word").
                    tokens.all { token -> words.any { it.startsWith(token) } } -> 1
                    // Only found inside another word ("word" inside "password"): least relevant.
                    else -> 2
                }
            }
    }
}
