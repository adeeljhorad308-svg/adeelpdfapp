package com.adeelit.pdf.core.pdf.params

import android.graphics.Bitmap
import java.io.File

enum class SignRepeatMode {
    THIS_PAGE, ALL_PAGES, LAST_PAGE
}

data class SignParams(
    val jobId: String = "sign_${System.currentTimeMillis()}",
    val inputFile: File,
    val outputFile: File,
    val signatureBitmap: Bitmap,
    val targetPageIndex: Int = 0,
    val normX: Float = 0.5f,
    val normY: Float = 0.5f,
    val normWidth: Float = 0.3f,
    val normHeight: Float = 0.15f,
    val repeatMode: SignRepeatMode = SignRepeatMode.THIS_PAGE
)
