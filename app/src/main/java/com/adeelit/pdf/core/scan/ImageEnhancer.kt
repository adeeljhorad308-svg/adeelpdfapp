package com.adeelit.pdf.core.scan

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Look applied to a scanned page. */
enum class ScanFilter(val label: String) {
    ORIGINAL("Original"),
    ENHANCED("Magic"),
    LIGHTEN("Lighten"),
    GRAYSCALE("Grayscale"),
    BLACK_WHITE("B&W")
}

/**
 * Document clean-up in plain Kotlin on ARGB pixel arrays.
 *
 * The page brightness is estimated block by block (the paper colour under shadows and uneven
 * light), every pixel is divided by that estimate so the paper becomes even white, and a contrast
 * curve then darkens ink. This removes shadows and yellow tint without destroying colour.
 */
object ImageEnhancer {

    private const val DIM_LEVEL = 110
    private const val MIN_PAPER = 60f

    private fun averageBrightness(px: IntArray): Int {
        var sum = 0L
        var n = 0
        var i = 0
        while (i < px.size) {
            val p = px[i]
            sum += (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
            n++
            i += 7
        }
        return if (n == 0) 255 else (sum / n).toInt()
    }

    /** 3x3 average, in place. */
    private fun denoise(px: IntArray, w: Int, h: Int) {
        val src = px.copyOf()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                var r = 0
                var g = 0
                var b = 0
                for (dy in -1..1) for (dx in -1..1) {
                    val p = src[(y + dy) * w + x + dx]
                    r += (p shr 16) and 0xFF
                    g += (p shr 8) and 0xFF
                    b += p and 0xFF
                }
                px[y * w + x] = (0xFF shl 24) or ((r / 9) shl 16) or ((g / 9) shl 8) or (b / 9)
            }
        }
    }

    /** Edits [px] (ARGB_8888, [w] x [h]) in place. */
    fun apply(px: IntArray, w: Int, h: Int, filter: ScanFilter) {
        if (filter == ScanFilter.ORIGINAL || w < 8 || h < 8) return

        // Dim photos are noisy: smooth them first so the clean-up does not turn noise into speckles.
        if (averageBrightness(px) < DIM_LEVEL) denoise(px, w, h)

        val cell = max(8, min(w, h) / 40)
        val gw = ceil(w / cell.toDouble()).toInt()
        val gh = ceil(h / cell.toDouble()).toInt()
        val bg = estimateBackground(px, w, h, cell, gw, gh)

        for (y in 0 until h) {
            val fy = ((y + 0.5f) / cell - 0.5f).coerceIn(0f, (gh - 1).toFloat())
            val y0 = fy.toInt()
            val y1 = min(y0 + 1, gh - 1)
            val ty = fy - y0
            for (x in 0 until w) {
                val fx = ((x + 0.5f) / cell - 0.5f).coerceIn(0f, (gw - 1).toFloat())
                val x0 = fx.toInt()
                val x1 = min(x0 + 1, gw - 1)
                val tx = fx - x0

                val i = y * w + x
                val p = px[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF

                val bgR = bilinear(bg[0], gw, x0, x1, y0, y1, tx, ty)
                val bgG = bilinear(bg[1], gw, x0, x1, y0, y1, tx, ty)
                val bgB = bilinear(bg[2], gw, x0, x1, y0, y1, tx, ty)

                // Never brighten a dark area by more than ~3x, or noise becomes white speckles. The limit is on the
                // overall brightness, not per colour: a warm lamp leaves little blue, and a per-colour limit would keep it yellow.
                val bgLum = 0.299f * bgR + 0.587f * bgG + 0.114f * bgB
                val lift = max(1f, MIN_PAPER / max(bgLum, 1f))
                val nr = r / max(bgR * lift, 1f)
                val ng = g / max(bgG * lift, 1f)
                val nb = b / max(bgB * lift, 1f)

                when (filter) {
                    ScanFilter.ENHANCED -> {
                        px[i] = pack(curve(nr), curve(ng), curve(nb))
                    }
                    ScanFilter.LIGHTEN -> {
                        px[i] = pack(curveLight(nr), curveLight(ng), curveLight(nb))
                    }
                    ScanFilter.GRAYSCALE -> {
                        val v = curve(0.299f * nr + 0.587f * ng + 0.114f * nb)
                        px[i] = pack(v, v, v)
                    }
                    ScanFilter.BLACK_WHITE -> {
                        val n = 0.299f * nr + 0.587f * ng + 0.114f * nb
                        val v = (((n - 0.62f) / 0.18f).coerceIn(0f, 1f) * 255f).toInt()
                        px[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
                    }
                    ScanFilter.ORIGINAL -> Unit
                }
            }
        }

        if (filter == ScanFilter.ENHANCED || filter == ScanFilter.LIGHTEN || filter == ScanFilter.GRAYSCALE) {
            sharpen(px, w, h, 0.45f)
        }
    }

    /** Manual brightness and contrast, both -50..50. Does nothing when both are 0. */
    fun adjust(px: IntArray, brightness: Int, contrast: Int) {
        if (brightness == 0 && contrast == 0) return
        val gain = 1f + contrast / 100f
        val shift = brightness * 2.55f
        val lut = IntArray(256) { v -> (((v - 128) * gain) + 128f + shift).toInt().coerceIn(0, 255) }
        for (i in px.indices) {
            val p = px[i]
            px[i] = (0xFF shl 24) or (lut[(p shr 16) and 0xFF] shl 16) or (lut[(p shr 8) and 0xFF] shl 8) or lut[p and 0xFF]
        }
    }
    /** Ink gets darker, paper stays white. [n] is the pixel divided by the paper colour. */
    private fun curve(n: Float): Int {
        val t = ((n - 0.22f) / (0.88f - 0.22f)).coerceIn(0f, 1f)
        return (t.pow(1.15f) * 255f + 0.5f).toInt().coerceIn(0, 255)
    }

    /** Softer curve: keeps more detail in light ink and faint pencil. */
    private fun curveLight(n: Float): Int {
        val t = ((n - 0.10f) / (0.88f - 0.10f)).coerceIn(0f, 1f)
        return (t.pow(0.9f) * 255f + 0.5f).toInt().coerceIn(0, 255)
    }

    private fun pack(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    private fun bilinear(grid: FloatArray, gw: Int, x0: Int, x1: Int, y0: Int, y1: Int, tx: Float, ty: Float): Float {
        val a = grid[y0 * gw + x0]
        val b = grid[y0 * gw + x1]
        val c = grid[y1 * gw + x0]
        val d = grid[y1 * gw + x1]
        val top = a + (b - a) * tx
        val bottom = c + (d - c) * tx
        return top + (bottom - top) * ty
    }

    /**
     * Per block, the average colour of the brightest ~20% of pixels (the paper, not the ink),
     * then smoothed so there are no visible blocks.
     */
    private fun estimateBackground(px: IntArray, w: Int, h: Int, cell: Int, gw: Int, gh: Int): Array<FloatArray> {
        val out = Array(3) { FloatArray(gw * gh) }
        val hist = IntArray(64)
        for (gy in 0 until gh) {
            for (gx in 0 until gw) {
                val xs = gx * cell
                val ys = gy * cell
                val xe = min(xs + cell, w)
                val ye = min(ys + cell, h)
                hist.fill(0)
                for (y in ys until ye) {
                    for (x in xs until xe) {
                        val p = px[y * w + x]
                        val lum = (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
                        hist[lum shr 2]++
                    }
                }
                val count = (xe - xs) * (ye - ys)
                var acc = 0
                var cut = 63
                for (bin in 63 downTo 0) {
                    acc += hist[bin]
                    if (acc >= count * 0.20f) {
                        cut = bin
                        break
                    }
                }
                var sr = 0L
                var sg = 0L
                var sb = 0L
                var n = 0
                for (y in ys until ye) {
                    for (x in xs until xe) {
                        val p = px[y * w + x]
                        val lum = (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
                        if ((lum shr 2) >= cut) {
                            sr += (p shr 16) and 0xFF
                            sg += (p shr 8) and 0xFF
                            sb += p and 0xFF
                            n++
                        }
                    }
                }
                val idx = gy * gw + gx
                if (n > 0) {
                    out[0][idx] = sr.toFloat() / n
                    out[1][idx] = sg.toFloat() / n
                    out[2][idx] = sb.toFloat() / n
                } else {
                    out[0][idx] = 255f; out[1][idx] = 255f; out[2][idx] = 255f
                }
            }
        }
        repeat(2) {
            for (c in 0 until 3) out[c] = smoothGrid(out[c], gw, gh)
        }
        return out
    }

    private fun smoothGrid(src: FloatArray, gw: Int, gh: Int): FloatArray {
        val dst = FloatArray(src.size)
        for (y in 0 until gh) {
            for (x in 0 until gw) {
                var sum = 0f
                var n = 0
                for (dy in -1..1) {
                    for (dx in -1..1) {
                        val xx = x + dx
                        val yy = y + dy
                        if (xx in 0 until gw && yy in 0 until gh) {
                            sum += src[yy * gw + xx]; n++
                        }
                    }
                }
                dst[y * gw + x] = sum / n
            }
        }
        return dst
    }

    /** Light unsharp mask so text edges look crisp. */
    private fun sharpen(px: IntArray, w: Int, h: Int, amount: Float) {
        val src = px.copyOf()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val c = src[i]
                val u = src[i - w]
                val d = src[i + w]
                val l = src[i - 1]
                val r = src[i + 1]
                var out = 0xFF shl 24
                for (shift in intArrayOf(16, 8, 0)) {
                    val cv = (c shr shift) and 0xFF
                    val avg = (((u shr shift) and 0xFF) + ((d shr shift) and 0xFF) +
                        ((l shr shift) and 0xFF) + ((r shr shift) and 0xFF)) / 4f
                    val v = (cv + (cv - avg) * amount * 2f).toInt().coerceIn(0, 255)
                    out = out or (v shl shift)
                }
                px[i] = out
            }
        }
    }
}

/** Focus / blur measurements on 8-bit brightness data. */
object ImageSharpness {

    /**
     * Variance of the Laplacian over a window: higher means crisper detail.
     * [row] gives the byte at (x, y) so callers can read from a camera buffer or an array.
     */
    inline fun laplacianVariance(left: Int, top: Int, width: Int, height: Int, step: Int, row: (Int, Int) -> Int): Float {
        if (width < 3 * step || height < 3 * step) return 0f
        var sum = 0.0
        var sumSq = 0.0
        var n = 0
        var y = top + step
        while (y < top + height - step) {
            var x = left + step
            while (x < left + width - step) {
                val lap = 4 * row(x, y) - row(x - step, y) - row(x + step, y) - row(x, y - step) - row(x, y + step)
                sum += lap
                sumSq += lap.toDouble() * lap
                n++
                x += step
            }
            y += step
        }
        if (n == 0) return 0f
        val mean = sum / n
        return (sumSq / n - mean * mean).toFloat()
    }

    fun laplacianVariance(luma: ByteArray, w: Int, h: Int): Float =
        laplacianVariance(0, 0, w, h, 1) { x, y -> luma[y * w + x].toInt() and 0xFF }
}
