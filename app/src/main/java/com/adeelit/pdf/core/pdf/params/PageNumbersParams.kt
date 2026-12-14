package com.adeelit.pdf.core.pdf.params

import java.io.File

enum class PageNumberPosition {
    TOP_LEFT, TOP_CENTER, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT
}

enum class PageNumberFormat {
    NUMBER_ONLY,
    PAGE_N,
    PAGE_N_OF_M,
    NUM_OF_M
}

data class PageNumbersParams(
    val jobId: String = "pagenumbers_${System.currentTimeMillis()}",
    val inputFile: File,
    val outputFile: File,
    val position: PageNumberPosition = PageNumberPosition.BOTTOM_CENTER,
    val startNumber: Int = 1,
    val format: PageNumberFormat = PageNumberFormat.PAGE_N_OF_M,
    val password: String? = null
)
