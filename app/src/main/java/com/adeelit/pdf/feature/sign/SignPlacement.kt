package com.adeelit.pdf.feature.sign

/** Where the signature sits on the page preview, as fractions of the page: centre ([x], [y] from the top-left) and [width]. */
data class SignPlacement(val x: Float = 0.5f, val y: Float = 0.75f, val width: Float = 0.3f) {

    /** Applies a drag ([panX], [panY] as fractions of the page) and a pinch ([zoom], 1 = no change); keeps the signature on the page. */
    fun transformed(panX: Float, panY: Float, zoom: Float): SignPlacement = SignPlacement(
        x = (x + panX).coerceIn(0f, 1f),
        y = (y + panY).coerceIn(0f, 1f),
        width = (width * zoom).coerceIn(MIN_WIDTH, MAX_WIDTH)
    )

    companion object {
        const val MIN_WIDTH = 0.1f
        const val MAX_WIDTH = 0.8f
    }
}

/** Text of the bottom button of the Sign screen. [pageNumber] is the page as people count it (1-based). */
internal fun signButtonLabel(repeatMode: String, pageNumber: Int, pageCount: Int): String = when (repeatMode) {
    "ALL" -> if (pageCount == 1) "Sign the page" else "Sign all $pageCount pages"
    "LAST" -> "Sign the last page"
    else -> "Sign page $pageNumber"
}

/** The page shown in the preview for each choice. Zero-based. */
internal fun signPreviewPage(repeatMode: String, targetPageIndex: Int, pageCount: Int): Int = when (repeatMode) {
    "LAST" -> (pageCount - 1).coerceAtLeast(0)
    "ALL" -> 0
    else -> targetPageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
}
