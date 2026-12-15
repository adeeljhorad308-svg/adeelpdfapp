package com.adeelit.pdf.core.scan

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** What one live camera frame looks like to the scanner. */
data class FrameInfo(
    /** Document outline in upright, normalised coordinates, or null if none was found. */
    val quad: DocQuad?,
    /** Detail level of the centre of the frame (higher is sharper). */
    val sharpness: Float,
    /** Average brightness change since the previous frame (0 when the phone is still). */
    val motion: Float,
    /** 0..1: how sure we are the outline is a real document. */
    val confidence: Float,
    /** Share of the frame covered by the outline (0..1). */
    val area: Float,
    /** False when the outline touches the frame edge (part of the page is cut off). */
    val complete: Boolean,
    /** Average brightness of the frame, 0..255. */
    val brightness: Float,
    val timestampMs: Long
)

/**
 * Looks at every preview frame: finds the document, measures focus sharpness at full analysis
 * resolution and how much the phone is moving. Runs on a background executor.
 */
class FrameAnalyzer(private val onFrame: (FrameInfo) -> Unit) : ImageAnalysis.Analyzer {

    private var previous: ByteArray? = null

    override fun analyze(image: ImageProxy) {
        try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val w = image.width
            val h = image.height
            val rotation = image.imageInfo.rotationDegrees

            fun luma(x: Int, y: Int): Int = buffer.get(y * rowStride + x * pixelStride).toInt() and 0xFF

            // Upright, down-scaled copy for document detection and motion.
            val uprightW = if (rotation % 180 == 0) w else h
            val uprightH = if (rotation % 180 == 0) h else w
            fun lumaUp(ux: Int, uy: Int): Int {
                val cx = ux.coerceIn(0, uprightW - 1)
                val cy = uy.coerceIn(0, uprightH - 1)
                return when (rotation) {
                    90 -> luma(cy, h - 1 - cx)
                    180 -> luma(w - 1 - cx, h - 1 - cy)
                    270 -> luma(w - 1 - cy, cx)
                    else -> luma(cx, cy)
                }
            }
            val scale = TARGET_EDGE / max(uprightW, uprightH).toFloat()
            val ow = max(8, (uprightW * scale).toInt())
            val oh = max(8, (uprightH * scale).toInt())
            val small = ByteArray(ow * oh)
            // Average a few samples per output pixel (not a single one) so fine lines blur instead of turning into dots.
            val block = max(1, (1f / scale).toInt())
            val taps = if (block >= 2) 3 else 1
            for (oy in 0 until oh) {
                for (ox in 0 until ow) {
                    var sum = 0
                    for (ty in 0 until taps) {
                        for (tx in 0 until taps) {
                            val ux = (ox / scale + (tx + 0.5f) * block / taps - block / 2f).toInt()
                            val uy = (oy / scale + (ty + 0.5f) * block / taps - block / 2f).toInt()
                            sum += lumaUp(ux, uy)
                        }
                    }
                    small[oy * ow + ox] = (sum / (taps * taps)).toByte()
                }
            }
            var motion = 0f
            val prev = previous
            if (prev != null && prev.size == small.size) {
                var diff = 0L
                for (i in small.indices) {
                    diff += abs((small[i].toInt() and 0xFF) - (prev[i].toInt() and 0xFF))
                }
                motion = diff.toFloat() / small.size
            }
            previous = small

            var lumaSum = 0L
            for (b in small) lumaSum += b.toInt() and 0xFF
            val avg = lumaSum.toFloat() / small.size
            val found = DocumentDetector.detectDetailed(small, ow, oh, fast = true)
            val sharp = sharpnessOf(found?.quad, uprightW, uprightH, ::lumaUp)
            onFrame(
                FrameInfo(
                    found?.quad, sharp, motion, found?.confidence ?: 0f, found?.areaFraction ?: 0f,
                    found?.complete ?: false, avg, System.currentTimeMillis()
                )
            )
        } catch (_: Exception) {
            // A bad frame is simply skipped.
        } finally {
            image.close()
        }
    }

    /**
     * Focus quality: the largest detail level of a few windows on the page (or the middle of the frame when
     * no page is found). A blank margin in the middle of the page must not look "out of focus".
     */
    private fun sharpnessOf(quad: DocQuad?, uw: Int, uh: Int, lumaUp: (Int, Int) -> Int): Float {
        val win = min(160, min(uw, uh) / 3)
        if (quad == null) {
            return ImageSharpness.laplacianVariance((uw - win) / 2, (uh - win) / 2, win, win, 1) { x, y -> lumaUp(x, y) }
        }
        val pts = quad.toList()
        val minX = pts.minOf { it.x } * uw
        val maxX = pts.maxOf { it.x } * uw
        val minY = pts.minOf { it.y } * uh
        val maxY = pts.maxOf { it.y } * uh
        var best = 0f
        for (gy in 0 until 3) {
            for (gx in 0 until 3) {
                val cx = minX + (maxX - minX) * (0.2f + 0.3f * gx)
                val cy = minY + (maxY - minY) * (0.2f + 0.3f * gy)
                val x0 = (cx - win / 2).toInt().coerceIn(0, uw - win)
                val y0 = (cy - win / 2).toInt().coerceIn(0, uh - win)
                val v = ImageSharpness.laplacianVariance(x0, y0, win, win, 2) { x, y -> lumaUp(x, y) }
                if (v > best) best = v
            }
        }
        return best
    }

    private companion object {
        const val TARGET_EDGE = 200f
    }
}
