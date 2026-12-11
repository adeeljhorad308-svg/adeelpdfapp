package com.adeelit.pdf.domain.model

enum class ToolType(val code: String, val displayName: String) {
    ROTATE("rotate", "Rotate PDF"),
    MERGE("merge", "Merge PDF"),
    SPLIT("split", "Split PDF"),
    COMPRESS("compress", "Compress PDF"),
    IMAGES_TO_PDF("images_to_pdf", "Images to PDF"),
    SCAN("scan", "Scan to PDF"),
    PDF_TO_IMAGES("pdf_to_images", "PDF to Images"),
    ORGANIZE("organize", "Organize Pages"),
    PROTECT("protect", "Protect PDF"),
    UNLOCK("unlock", "Unlock PDF"),
    WATERMARK("watermark", "Watermark PDF"),
    PAGE_NUMBERS("page_numbers", "Page Numbers"),
    SIGN("sign", "Sign PDF"),
    OCR("ocr", "Extract Text (OCR)"),
    PDF_TO_WORD("pdf_to_word", "PDF to Word"),
    VIEWER("viewer", "PDF Viewer")
}
