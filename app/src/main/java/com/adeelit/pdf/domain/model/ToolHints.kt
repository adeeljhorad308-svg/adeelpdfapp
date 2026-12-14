package com.adeelit.pdf.domain.model

import androidx.annotation.StringRes
import com.adeelit.pdf.R

/** One short line saying what the tool does, shown under its name on Home. */
@get:StringRes
val ToolItem.hintResId: Int
    get() = when (id) {
        "rotate" -> R.string.tool_rotate_hint
        "merge" -> R.string.tool_merge_hint
        "split" -> R.string.tool_split_hint
        "compress" -> R.string.tool_compress_hint
        "images_to_pdf" -> R.string.tool_images_to_pdf_hint
        "pdf_to_images" -> R.string.tool_pdf_to_images_hint
        "organize" -> R.string.tool_organize_hint
        "protect" -> R.string.tool_protect_hint
        "unlock" -> R.string.tool_unlock_hint
        "watermark" -> R.string.tool_watermark_hint
        "page_numbers" -> R.string.tool_page_numbers_hint
        "sign" -> R.string.tool_sign_hint
        "ocr" -> R.string.tool_ocr_hint
        "pdf_to_word" -> R.string.tool_pdf_to_word_hint
        else -> descriptionResId
    }