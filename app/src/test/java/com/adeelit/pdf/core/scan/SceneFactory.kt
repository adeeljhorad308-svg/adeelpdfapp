package com.adeelit.pdf.core.scan

import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Builds fake "phone photos" of a sheet of paper on a desk, with a known answer, for accuracy tests. */
object SceneFactory {

    enum class Desk { DARK, WOOD, LIGHT_GRAY, CLUTTERED, WHITE_DESK }

    class Scene(val luma: ByteArray, val w: Int, val h: Int, val truth: DocQuad, val desk: Desk)

    fun make(seed: Long, desk: Desk, w: Int = 220, h: Int = 293): Scene {
        val rnd = Random(seed)
        val landscape = rnd.nextInt(5) == 0
        val aspect = if (landscape) 1.414f else 0.707f // width / height of the sheet
        val fill = 0.50f + rnd.nextFloat() * 0.35f
        val angle = ((rnd.nextFloat() - 0.5f) * 2f * 22f) * (PI.toFloat() / 180f)
        val tiltX = (rnd.nextFloat() - 0.5f) * 0.16f
        val tiltY = (rnd.nextFloat() - 0.5f) * 0.16f

        // Sheet in frame coordinates (pixels), before perspective.
        var sheetH = h * fill * (if (landscape) 0.8f else 1f)
        var sheetW = sheetH * aspect
        if (sheetW > w * 0.92f) { sheetW = w * 0.92f; sheetH = sheetW / aspect }
        val cx = w / 2f + (rnd.nextFloat() - 0.5f) * w * 0.10f
        val cy = h / 2f + (rnd.nextFloat() - 0.5f) * h * 0.10f
        val corners = listOf(-0.5f to -0.5f, 0.5f to -0.5f, 0.5f to 0.5f, -0.5f to 0.5f).map { (u, v) ->
            var x = u * sheetW
            var y = v * sheetH
            val persp = 1f + tiltX * (y / sheetH) + tiltY * (x / sheetW)
            x *= persp
            y *= persp
            val rx = x * cos(angle) - y * sin(angle)
            val ry = x * sin(angle) + y * cos(angle)
            (cx + rx) to (cy + ry)
        }

        val inv = homographyFromQuad(corners) // pixel -> unit square

        val deskBase = when (desk) {
            Desk.DARK -> 35 + rnd.nextInt(50)
            Desk.WOOD -> 95 + rnd.nextInt(45)
            Desk.LIGHT_GRAY -> 168 + rnd.nextInt(26)
            Desk.CLUTTERED -> 60 + rnd.nextInt(60)
            Desk.WHITE_DESK -> 196 + rnd.nextInt(14)
        }
        val paperBase = 228 + rnd.nextInt(14)
        val stripeFreq = 0.08f + rnd.nextFloat() * 0.18f
        val stripeAngle = rnd.nextFloat() * PI.toFloat()

        // Clutter: a few boxes near the sheet.
        class Box(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val v: Int)
        val boxes = ArrayList<Box>()
        if (desk == Desk.CLUTTERED) {
            repeat(3 + rnd.nextInt(3)) {
                val bw = w * (0.08f + rnd.nextFloat() * 0.2f)
                val bh = h * (0.05f + rnd.nextFloat() * 0.15f)
                val bx = rnd.nextFloat() * (w - bw)
                val by = rnd.nextFloat() * (h - bh)
                boxes += Box(bx, by, bx + bw, by + bh, if (rnd.nextBoolean()) 200 + rnd.nextInt(50) else 20 + rnd.nextInt(40))
            }
        }

        val shadowSide = rnd.nextInt(4)
        val gradX = (rnd.nextFloat() - 0.5f) * 0.18f
        val gradY = (rnd.nextFloat() - 0.5f) * 0.18f
        val luma = ByteArray(w * h)
        val inside = BooleanArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val (u, v) = apply(inv, x + 0.5f, y + 0.5f)
                val onSheet = u in 0f..1f && v in 0f..1f
                var value: Float
                if (onSheet) {
                    inside[y * w + x] = true
                    value = paperBase * (1f + gradX * (u - 0.5f) + gradY * (v - 0.5f))
                    // text lines
                    if (u in 0.08f..0.92f && v in 0.08f..0.92f) {
                        val line = ((v - 0.08f) / 0.84f * 34f)
                        val frac = line - line.toInt()
                        val textRow = frac in 0.30f..0.62f
                        val word = (u * 36f).toInt()
                        val hash = (word * 7919 + line.toInt() * 104729 + 13) and 0x7fffffff
                        val textCol = hash % 10 < 6
                        if (textRow && textCol && (line.toInt() % 7 != 6)) value = 70f
                    }
                } else {
                    value = deskBase.toFloat()
                    if (desk == Desk.WOOD) {
                        val t = x * cos(stripeAngle) + y * sin(stripeAngle)
                        value += 14f * sin(t * stripeFreq * 6.28f) + 6f * sin(t * stripeFreq * 19f)
                    }
                    for (b in boxes) if (x >= b.x0 && x <= b.x1 && y >= b.y0 && y <= b.y1) value = b.v.toFloat()
                    // soft shadow of the sheet on the desk
                    val dist = distanceOutside(u, v)
                    val side = when (shadowSide) { 0 -> u > 1f; 1 -> u < 0f; 2 -> v > 1f; else -> v < 0f }
                    if (side && dist < 0.12f) value *= 0.80f + 0.20f * (dist / 0.12f)
                }
                value += (rnd.nextGaussian() * 4.0).toFloat()
                luma[y * w + x] = value.coerceIn(0f, 255f).toInt().toByte()
            }
        }
        // light blur like a real lens
        val blurred = DocumentDetector.boxBlur(IntArray(w * h) { luma[it].toInt() and 0xFF }, w, h, 1)
        for (i in luma.indices) luma[i] = blurred[i].toByte()

        val truth = DocQuad(
            Corner(corners[0].first / (w - 1), corners[0].second / (h - 1)),
            Corner(corners[1].first / (w - 1), corners[1].second / (h - 1)),
            Corner(corners[2].first / (w - 1), corners[2].second / (h - 1)),
            Corner(corners[3].first / (w - 1), corners[3].second / (h - 1))
        )
        return Scene(luma, w, h, truth, desk)
    }

    private fun distanceOutside(u: Float, v: Float): Float {
        val du = max(max(-u, u - 1f), 0f)
        val dv = max(max(-v, v - 1f), 0f)
        return max(du, dv)
    }

    /** Overlap of two convex quads, as intersection over union, by sampling pixels. */
    fun iou(a: DocQuad, b: DocQuad, w: Int, h: Int): Float {
        val pa = a.toList().map { it.x * (w - 1) to it.y * (h - 1) }
        val pb = b.toList().map { it.x * (w - 1) to it.y * (h - 1) }
        var inter = 0
        var union = 0
        for (y in 0 until h) for (x in 0 until w) {
            val ia = insideConvex(pa, x + 0.5f, y + 0.5f)
            val ib = insideConvex(pb, x + 0.5f, y + 0.5f)
            if (ia && ib) inter++
            if (ia || ib) union++
        }
        return if (union == 0) 0f else inter.toFloat() / union
    }

    /** Largest distance between matching corners, as a fraction of the frame diagonal. */
    fun cornerError(a: DocQuad, b: DocQuad, w: Int, h: Int): Float {
        val diag = kotlin.math.sqrt((w * w + h * h).toFloat())
        return a.toList().zip(b.toList()).maxOf { (p, q) ->
            val dx = (p.x - q.x) * (w - 1)
            val dy = (p.y - q.y) * (h - 1)
            kotlin.math.sqrt(dx * dx + dy * dy) / diag
        }
    }

    private fun insideConvex(p: List<Pair<Float, Float>>, x: Float, y: Float): Boolean {
        var sign = 0
        for (i in 0 until 4) {
            val (x1, y1) = p[i]
            val (x2, y2) = p[(i + 1) % 4]
            val cross = (x2 - x1) * (y - y1) - (y2 - y1) * (x - x1)
            val s = if (cross > 0) 1 else if (cross < 0) -1 else 0
            if (s != 0) { if (sign == 0) sign = s else if (sign != s) return false }
        }
        return true
    }

    // --- homography helpers: maps the quad onto the unit square ---
    private fun homographyFromQuad(q: List<Pair<Float, Float>>): DoubleArray {
        // Solve for H taking the quad corners to (0,0),(1,0),(1,1),(0,1).
        val dst = listOf(0.0 to 0.0, 1.0 to 0.0, 1.0 to 1.0, 0.0 to 1.0)
        val a = Array(8) { DoubleArray(9) }
        for (i in 0 until 4) {
            val x = q[i].first.toDouble()
            val y = q[i].second.toDouble()
            val u = dst[i].first
            val v = dst[i].second
            a[i * 2] = doubleArrayOf(x, y, 1.0, 0.0, 0.0, 0.0, -u * x, -u * y, u)
            a[i * 2 + 1] = doubleArrayOf(0.0, 0.0, 0.0, x, y, 1.0, -v * x, -v * y, v)
        }
        for (c in 0 until 8) {
            var p = c
            for (r in c + 1 until 8) if (abs(a[r][c]) > abs(a[p][c])) p = r
            val tmp = a[c]; a[c] = a[p]; a[p] = tmp
            for (r in 0 until 8) {
                if (r == c) continue
                val f = a[r][c] / a[c][c]
                for (k in c until 9) a[r][k] -= f * a[c][k]
            }
        }
        val h = DoubleArray(9)
        for (i in 0 until 8) h[i] = a[i][8] / a[i][i]
        h[8] = 1.0
        return h
    }

    private fun apply(h: DoubleArray, x: Float, y: Float): Pair<Float, Float> {
        val d = h[6] * x + h[7] * y + h[8]
        return ((h[0] * x + h[1] * y + h[2]) / d).toFloat() to ((h[3] * x + h[4] * y + h[5]) / d).toFloat()
    }
}
