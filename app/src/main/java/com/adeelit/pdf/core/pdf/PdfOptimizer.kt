package com.adeelit.pdf.core.pdf

import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import timber.log.Timber

object PdfOptimizer {

    /**
     * Shared cleanup step for PDF documents:
     * - Removes page thumbnails (/Thumb)
     * - Removes PieceInfo metadata
     * - Removes embedded JavaScript / OpenAction scripts
     */
    fun cleanup(doc: PDDocument) {
        try {
            val catalog = doc.documentCatalog

            // 1. Clear OpenAction scripts
            catalog.openAction = null

            // 2. Clear page-level thumbnails and PieceInfo
            for (page in doc.pages) {
                page.cosObject.removeItem(COSName.THUMB)
                page.cosObject.removeItem(COSName.getPDFName("PieceInfo"))
            }
        } catch (e: Exception) {
            Timber.w(e, "Error performing PdfOptimizer cleanup")
        }
    }
}
