package com.adeelit.pdf.core.pdf.engine

import java.io.File

interface PdfEngine<P> {
    suspend fun process(
        params: P,
        onProgress: (percent: Int, message: String) -> Unit
    ): File
}
