package com.adeelit.pdf.core.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PdfRendererManager @Inject constructor() {

    private val mutex = Mutex()
    private var currentFile: File? = null
    private var pfd: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null

    // Bounded 20MB LRU Cache for rendered bitmaps to prevent OOM
    private val maxCacheSize = (Runtime.getRuntime().maxMemory() / 8).toInt().coerceAtMost(20 * 1024 * 1024)
    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheSize) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount
        }
    }

    suspend fun openFile(file: File): Int = mutex.withLock {
        closeCurrentLocked()
        currentFile = file
        try {
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            pfd = descriptor
            val renderer = PdfRenderer(descriptor)
            pdfRenderer = renderer
            renderer.pageCount
        } catch (e: Exception) {
            Timber.e(e, "Error opening PdfRenderer for file: ${file.absolutePath}")
            closeCurrentLocked()
            0
        }
    }

    suspend fun getPageCount(): Int = mutex.withLock {
        pdfRenderer?.pageCount ?: 0
    }

    suspend fun renderPage(
        pageIndex: Int,
        targetWidth: Int,
        invertColors: Boolean = false
    ): Bitmap? = withContext(Dispatchers.IO) {
        // Downsample target width to sensible screen limits to save RAM
        val boundedWidth = targetWidth.coerceIn(200, 1080)
        val cacheKey = "${currentFile?.absolutePath}_${pageIndex}_${boundedWidth}_$invertColors"

        bitmapCache.get(cacheKey)?.let { cachedBitmap ->
            if (!cachedBitmap.isRecycled) {
                return@withContext cachedBitmap
            }
        }

        mutex.withLock {
            val renderer = pdfRenderer ?: return@withContext null
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null

            try {
                renderer.openPage(pageIndex).use { page ->
                    val aspectRatio = page.height.toFloat() / page.width.toFloat()
                    val width = boundedWidth
                    val height = (width * aspectRatio).toInt().coerceAtLeast(200)

                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE) // White background

                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    val finalBitmap = if (invertColors) {
                        invertBitmapColors(bitmap)
                    } else {
                        bitmap
                    }

                    bitmapCache.put(cacheKey, finalBitmap)
                    finalBitmap
                }
            } catch (e: Exception) {
                Timber.e(e, "Error rendering page $pageIndex")
                null
            }
        }
    }

    suspend fun close() = mutex.withLock {
        closeCurrentLocked()
    }

    private fun closeCurrentLocked() {
        try {
            pdfRenderer?.close()
        } catch (e: Exception) {
            Timber.w(e, "Error closing PdfRenderer")
        }
        try {
            pfd?.close()
        } catch (e: Exception) {
            Timber.w(e, "Error closing ParcelFileDescriptor")
        }
        pdfRenderer = null
        pfd = null
        currentFile = null
        bitmapCache.evictAll()
    }

    private fun invertBitmapColors(source: Bitmap): Bitmap {
        val inverted = Bitmap.createBitmap(source.width, source.height, source.config ?: Bitmap.Config.ARGB_8888)
        val canvas = Canvas(inverted)
        val paint = Paint()

        val matrix = floatArrayOf(
            -1.0f,  0.0f,  0.0f, 0.0f, 255.0f,
             0.0f, -1.0f,  0.0f, 0.0f, 255.0f,
             0.0f,  0.0f, -1.0f, 0.0f, 255.0f,
             0.0f,  0.0f,  0.0f, 1.0f,   0.0f
        )
        paint.colorFilter = ColorMatrixColorFilter(ColorMatrix(matrix))
        canvas.drawBitmap(source, 0f, 0f, paint)
        return inverted
    }
}
