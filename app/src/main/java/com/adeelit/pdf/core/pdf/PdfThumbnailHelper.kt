package com.adeelit.pdf.core.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PdfThumbnailHelper {

    private val mutex = Mutex()
    private val memoryCache = LruCache<String, Bitmap>(100)

    fun getMemoryCached(
        fileUri: String,
        pageIndex: Int = 0,
        targetWidthDp: Int = 120
    ): Bitmap? {
        val lastMod = if (fileUri.startsWith("/")) File(fileUri).lastModified() else 0L
        val cacheKey = "$fileUri-$pageIndex-$targetWidthDp-$lastMod"
        val bitmap = memoryCache.get(cacheKey)
        return if (bitmap != null && !bitmap.isRecycled) bitmap else null
    }

    suspend fun getThumbnail(
        context: Context,
        fileUri: String,
        pageIndex: Int = 0,
        targetWidthDp: Int = 120
    ): Bitmap? = withContext(Dispatchers.IO) {
        val lastMod = if (fileUri.startsWith("/")) File(fileUri).lastModified() else 0L
        val cacheKey = "$fileUri-$pageIndex-$targetWidthDp-$lastMod"
        memoryCache.get(cacheKey)?.let {
            if (!it.isRecycled) return@withContext it
        }

        val hash = cacheKey.hashCode().toString()
        val diskFile = File(context.cacheDir, "thumbs/$hash.jpg")
        if (diskFile.exists() && diskFile.length() > 0L) {
            val cached = BitmapFactory.decodeFile(diskFile.absolutePath)
            if (cached != null) {
                memoryCache.put(cacheKey, cached)
                return@withContext cached
            }
        }

        mutex.withLock {
            memoryCache.get(cacheKey)?.let {
                if (!it.isRecycled) return@withLock it
            }

            try {
                val uri = Uri.parse(fileUri)
                val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@withLock null
                pfd.use { descriptor ->
                    val renderer = PdfRenderer(descriptor)
                    if (renderer.pageCount <= pageIndex) {
                        renderer.close()
                        return@withLock null
                    }
                    val page = renderer.openPage(pageIndex)
                    val density = context.resources.displayMetrics.density
                    val targetW = (targetWidthDp * density).toInt().coerceIn(120, 320)
                    val scale = targetW.toFloat() / page.width.toFloat()
                    val targetH = (page.height * scale).toInt().coerceIn(120, 480)

                    val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bitmap)
                    canvas.drawColor(android.graphics.Color.WHITE)

                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    renderer.close()

                    diskFile.parentFile?.mkdirs()
                    FileOutputStream(diskFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    memoryCache.put(cacheKey, bitmap)
                    bitmap
                }
            } catch (e: Exception) {
                null
            }
        }
    }
}
