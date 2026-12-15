package com.adeelit.pdf.core.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** One page of an in-progress scan. The source file is always upright; edits are applied lazily. */
data class ScanPage(
    val id: String,
    val sourceFile: File,
    val quad: DocQuad,
    val filter: ScanFilter = ScanFilter.ENHANCED,
    /** Extra clockwise rotation in degrees (0, 90, 180, 270) applied after cropping. */
    val rotation: Int = 0,
    /** Manual brightness, -50..50 (0 = unchanged). */
    val brightness: Int = 0,
    /** Manual contrast, -50..50 (0 = unchanged). */
    val contrast: Int = 0,
    /** True when the photo looked soft; the review screen offers to retake it. */
    val looksBlurry: Boolean = false
)

/** Decoding, cropping (perspective), filtering and saving of scanned pages. */
@Singleton
class ScanImageProcessor @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /** [sure] is true when the page edges were found with good confidence (otherwise the user should check the crop). */
    class Captured(val file: File, val quad: DocQuad?, val looksBlurry: Boolean, val sure: Boolean = false)

    /** Saves a camera JPEG as an upright, size-limited source file and analyses it. */
    suspend fun saveCapture(jpeg: ByteArray, rotationDegrees: Int, outFile: File, hint: DocQuad? = null): Captured = withContext(Dispatchers.Default) {
        val bitmap = decodeBytes(jpeg, SOURCE_MAX_EDGE) ?: throw IllegalStateException("Could not read the photo")
        finishSource(bitmap, rotationDegrees, outFile, hint)
    }

    /** Imports a gallery image the same way as a camera capture. */
    suspend fun importImage(uri: Uri, outFile: File): Captured = withContext(Dispatchers.Default) {
        val rotation = context.contentResolver.openInputStream(uri)?.use { input ->
            when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } ?: 0
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not open the image")
        val bitmap = decodeBytes(bytes, SOURCE_MAX_EDGE) ?: throw IllegalStateException("Could not read the image")
        finishSource(bitmap, rotation, outFile)
    }

    private fun finishSource(decoded: Bitmap, rotationDegrees: Int, outFile: File, hint: DocQuad? = null): Captured {
        val upright = if (rotationDegrees % 360 != 0) {
            val m = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true).also { if (it != decoded) decoded.recycle() }
        } else {
            decoded
        }
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { upright.compress(Bitmap.CompressFormat.JPEG, 88, it) }

        // Find the page on a small copy, then snap the corners onto the real edges on a bigger one.
        val analysis = lumaOf(upright, ANALYSIS_EDGE)
        val found = DocumentDetector.detectDetailed(analysis.first, analysis.second, analysis.third)
        val sure = found != null && found.confidence >= SURE_CONFIDENCE
        val rough = if (sure) found?.quad else hint ?: found?.quad
        val quad = rough?.let {
            val fine = lumaOf(upright, REFINE_EDGE)
            insetSlightly(DocumentDetector.refine(fine.first, fine.second, fine.third, it, trusted = true))
        }
        val sharp = lumaOf(upright, SHARPNESS_EDGE).let { ImageSharpness.laplacianVariance(it.first, it.second, it.third) }
        upright.recycle()
        return Captured(outFile, quad, looksBlurry = sharp < BLUR_THRESHOLD, sure = sure)
    }

    /** Re-runs edge detection on a saved source file (used by "Auto" in the crop editor). */
    suspend fun detect(source: File): DocQuad? = withContext(Dispatchers.Default) {
        val bitmap = decodeFile(source, REFINE_EDGE) ?: return@withContext null
        val (luma, w, h) = lumaOf(bitmap, ANALYSIS_EDGE)
        val rough = DocumentDetector.detect(luma, w, h)
        val result = rough?.let {
            val fine = lumaOf(bitmap, REFINE_EDGE)
            insetSlightly(DocumentDetector.refine(fine.first, fine.second, fine.third, it, trusted = true))
        }
        bitmap.recycle()
        result
    }

    /** Moves the corners a hair towards the middle so no sliver of desk is left at the page edge. */
    private fun insetSlightly(q: DocQuad, amount: Float = 0.002f): DocQuad {
        val pts = q.toList()
        val cx = pts.map { it.x }.average().toFloat()
        val cy = pts.map { it.y }.average().toFloat()
        fun pull(c: Corner) = Corner(c.x + (cx - c.x) * amount * 2f, c.y + (cy - c.y) * amount * 2f)
        return DocQuad(pull(q.tl), pull(q.tr), pull(q.br), pull(q.bl))
    }

    /** A bitmap of the page after crop, filter and rotation, no longer than [maxEdge] pixels. */
    suspend fun render(page: ScanPage, maxEdge: Int): Bitmap = withContext(Dispatchers.Default) {
        val source = decodeFile(page.sourceFile, maxEdge * 2)
            ?: throw IllegalStateException("Could not read the page")
        val warped = warp(source, page.quad, maxEdge)
        if (warped != source) source.recycle()

        val pixels = IntArray(warped.width * warped.height)
        warped.getPixels(pixels, 0, warped.width, 0, 0, warped.width, warped.height)
        ImageEnhancer.apply(pixels, warped.width, warped.height, page.filter)
        ImageEnhancer.adjust(pixels, page.brightness, page.contrast)
        warped.setPixels(pixels, 0, warped.width, 0, 0, warped.width, warped.height)

        if (page.rotation % 360 != 0) {
            val m = Matrix().apply { postRotate(page.rotation.toFloat()) }
            Bitmap.createBitmap(warped, 0, 0, warped.width, warped.height, m, true).also { warped.recycle() }
        } else {
            warped
        }
    }

    /**
     * Renders [page] into [outFile] as a JPEG that fits the per-page size budget for a scan of
     * [pageCount] pages: quality is lowered step by step, then the picture is made a little
     * smaller, until it fits. Returns the size in bytes.
     */
    suspend fun renderToFile(page: ScanPage, outFile: File, quality: ScanQuality, pageCount: Int): Long {
        val target = ScanSizePlanner.targetBytesPerPage(quality, pageCount)
        var bitmap = render(page, ScanSizePlanner.maxEdgeFor(quality, pageCount))
        try {
            var bytes = encode(bitmap, quality.startJpegQuality, target)
            var shrinks = 0
            while (bytes.size > target && shrinks < 3 && max(bitmap.width, bitmap.height) > 900) {
                val smaller = Bitmap.createScaledBitmap(
                    bitmap, (bitmap.width * 0.85f).roundToInt(), (bitmap.height * 0.85f).roundToInt(), true
                )
                if (smaller != bitmap) bitmap.recycle()
                bitmap = smaller
                bytes = encode(bitmap, quality.startJpegQuality - 10, target)
                shrinks++
            }
            withContext(Dispatchers.IO) {
                outFile.parentFile?.mkdirs()
                outFile.writeBytes(bytes)
            }
            return bytes.size.toLong()
        } finally {
            bitmap.recycle()
        }
    }

    /** Lowers JPEG quality (never below 45) until the picture fits [target] bytes. */
    private fun encode(bitmap: Bitmap, startQuality: Int, target: Long): ByteArray {
        var q = startQuality.coerceIn(45, 95)
        while (true) {
            val out = java.io.ByteArrayOutputStream(256 * 1024)
            bitmap.compress(Bitmap.CompressFormat.JPEG, q, out)
            val bytes = out.toByteArray()
            if (bytes.size <= target || q <= 45) return bytes
            q = max(45, q - 7)
        }
    }
    /** Puts both sides of an ID card on one white page (front on top, back below). */
    suspend fun composeIdCard(front: Bitmap, back: Bitmap, outFile: File) = withContext(Dispatchers.Default) {
        val pageW = 1240
        val pageH = 1754
        val page = Bitmap.createBitmap(pageW, pageH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(page)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val slotW = (pageW * 0.78f)
        val slotH = (pageH * 0.36f)
        fun draw(card: Bitmap, centerY: Float) {
            val scale = min(slotW / card.width, slotH / card.height)
            val dw = card.width * scale
            val dh = card.height * scale
            val left = (pageW - dw) / 2f
            val top = centerY - dh / 2f
            canvas.drawBitmap(card, null, android.graphics.RectF(left, top, left + dw, top + dh), paint)
        }
        draw(front, pageH * 0.27f)
        draw(back, pageH * 0.69f)
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { page.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        page.recycle()
    }

    /** Straightens the quadrilateral into a rectangle (perspective correction). */
    private fun warp(source: Bitmap, quad: DocQuad, maxEdge: Int): Bitmap {
        if (quad == DocQuad.FULL) {
            return scaleDown(source, maxEdge)
        }
        val sw = source.width.toFloat()
        val sh = source.height.toFloat()
        val pts = floatArrayOf(
            quad.tl.x * sw, quad.tl.y * sh,
            quad.tr.x * sw, quad.tr.y * sh,
            quad.br.x * sw, quad.br.y * sh,
            quad.bl.x * sw, quad.bl.y * sh
        )
        val top = hypot(pts[2] - pts[0], pts[3] - pts[1])
        val bottom = hypot(pts[4] - pts[6], pts[5] - pts[7])
        val left = hypot(pts[6] - pts[0], pts[7] - pts[1])
        val right = hypot(pts[4] - pts[2], pts[5] - pts[3])
        var outW = max(top, bottom)
        var outH = max(left, right)
        if (outW < 16f || outH < 16f) return scaleDown(source, maxEdge)
        val scale = min(1f, maxEdge / max(outW, outH))
        outW *= scale
        outH *= scale
        val ow = max(1, outW.roundToInt())
        val oh = max(1, outH.roundToInt())

        val dst = floatArrayOf(0f, 0f, ow.toFloat(), 0f, ow.toFloat(), oh.toFloat(), 0f, oh.toFloat())
        val matrix = Matrix()
        matrix.setPolyToPoly(pts, 0, dst, 0, 4)
        val out = Bitmap.createBitmap(ow, oh, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return out
    }

    private fun scaleDown(source: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= maxEdge) return source.copy(Bitmap.Config.ARGB_8888, true)
        val s = maxEdge / longest.toFloat()
        return Bitmap.createScaledBitmap(source, (source.width * s).roundToInt(), (source.height * s).roundToInt(), true)
    }

    /**
     * Shrinks by halving until close to the target, then a last small step. A single big bilinear
     * step skips most pixels (thin lines turn into dots and the page edge jumps around); halving
     * averages them like a proper area resample.
     */
    private fun areaScaled(bitmap: Bitmap, w: Int, h: Int): Bitmap {
        var cur = bitmap
        while (cur.width / 2 >= w && cur.height / 2 >= h) {
            val next = Bitmap.createScaledBitmap(cur, cur.width / 2, cur.height / 2, true)
            if (cur !== bitmap) cur.recycle()
            cur = next
        }
        if (cur.width == w && cur.height == h) return cur
        val last = Bitmap.createScaledBitmap(cur, w, h, true)
        if (cur !== bitmap && last !== cur) cur.recycle()
        return last
    }
    internal fun lumaOf(bitmap: Bitmap, maxEdge: Int): Triple<ByteArray, Int, Int> {
        val longest = max(bitmap.width, bitmap.height)
        val s = if (longest > maxEdge) maxEdge / longest.toFloat() else 1f
        val w = max(1, (bitmap.width * s).roundToInt())
        val h = max(1, (bitmap.height * s).roundToInt())
        val small = if (s < 1f) areaScaled(bitmap, w, h) else bitmap
        val pixels = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        if (small != bitmap) small.recycle()
        val luma = ByteArray(w * h) {
            val p = pixels[it]
            ((((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8).toByte()
        }
        return Triple(luma, w, h)
    }

    private fun decodeBytes(bytes: ByteArray, maxEdge: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxEdge) }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    fun decodeFile(file: File, maxEdge: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxEdge) }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    private fun sampleSize(w: Int, h: Int, maxEdge: Int): Int {
        var sample = 1
        var longest = max(w, h)
        while (longest / 2 >= maxEdge) {
            sample *= 2
            longest /= 2
        }
        return sample
    }

    companion object {
        const val SOURCE_MAX_EDGE = 2400
        private const val ANALYSIS_EDGE = 220
        private const val REFINE_EDGE = 1000
        private const val SURE_CONFIDENCE = 0.5f
        private const val SHARPNESS_EDGE = 720
        /** Laplacian variance of a 720 px copy below which a photo is called soft. */
        private const val BLUR_THRESHOLD = 12f
    }
}
