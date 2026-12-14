package com.adeelit.pdf.core.common

private val TOOL_SUFFIX = Regex(
    "_(?:rotated?|merged?|split|compress(?:ed)?|comp|protect(?:ed)?|prot|unlock(?:ed)?|watermark(?:ed)?|" +
        "pagenumbers?|page_numbers?|numbered|sign(?:ed)?|ocr|organi[sz]ed?|scan(?:ned)?|images_to_pdf|images?|pdf_to_images?|pdf_to_word)" +
        "_\\d{8}_\\d{4}(?:_\\d+)?(?=\\.[A-Za-z0-9]+$|$)"
)

/**
 * Turns "Report_compress_20261211_1904.pdf" into "Report.pdf" so lists show the name the person recognises.
 * Names that do not follow the app's "<name>_<tool>_<yyyyMMdd_HHmm>" pattern are returned unchanged.
 */
fun cleanDisplayName(fileName: String): String {
    var cleaned = fileName
    // Files processed several times carry several suffixes; strip them all.
    while (true) {
        val next = TOOL_SUFFIX.replace(cleaned, "")
        if (next == cleaned) break
        cleaned = next
    }
    return if (cleaned.isBlank() || cleaned.startsWith(".")) fileName else cleaned
}
