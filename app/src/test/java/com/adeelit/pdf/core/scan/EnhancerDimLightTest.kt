package com.adeelit.pdf.core.scan

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Random

/** A dim, warm-lit, noisy page must come out as even white paper with dark ink (no yellow cast, no grain). */
class EnhancerDimLightTest {
    private val w = 300
    private val h = 400

    private fun page(r: Int, g: Int, b: Int, noise: Int, seed: Long): Pair<IntArray, BooleanArray> {
        val rnd = Random(seed)
        val px = IntArray(w * h)
        val ink = BooleanArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            // a text line every 24 px, 3 px thick, with gaps
            val isInk = (y % 24) in 8..10 && (x % 40) < 28 && x in 30..270
            val shade = 1f - 0.12f * (x / w.toFloat()) // uneven light
            val n = if (noise > 0) rnd.nextInt(noise * 2 + 1) - noise else 0
            val k = if (isInk) 0.25f else 1f
            fun ch(v: Int) = ((v * shade * k) + n).toInt().coerceIn(0, 255)
            px[y * w + x] = (0xFF shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
            ink[y * w + x] = isInk
        }
        return px to ink
    }

    private fun check(r: Int, g: Int, b: Int, noise: Int, filter: ScanFilter) {
        val (px, ink) = page(r, g, b, noise, 7)
        ImageEnhancer.apply(px, w, h, filter)
        var sr = 0.0; var sg = 0.0; var sb = 0.0; var n = 0
        var white = 0
        var inkSum = 0.0; var inkN = 0
        for (i in px.indices) {
            val y = i / w; val x = i % w
            if (x < 12 || x > w - 12 || y < 12 || y > h - 12) continue
            val rr = (px[i] shr 16) and 0xFF; val gg = (px[i] shr 8) and 0xFF; val bb = px[i] and 0xFF
            if (ink[i]) {
                inkSum += (rr + gg + bb) / 3.0; inkN++
            } else {
                // only pixels away from ink (sharpening halo)
                val near = ink.getOrElse(i - w * 3) { false } || ink.getOrElse(i + w * 3) { false }
                if (near) continue
                sr += rr; sg += gg; sb += bb; n++
                if (rr >= 250 && gg >= 250 && bb >= 250) white++
            }
        }
        val mr = sr / n; val mg = sg / n; val mb = sb / n
        val whiteShare = white.toDouble() / n
        println("ENH ($r,$g,$b) noise=$noise $filter paper=(${mr.toInt()},${mg.toInt()},${mb.toInt()}) pureWhite=${"%.2f".format(whiteShare)} ink=${(inkSum / inkN).toInt()}")
        assertThat(minOf(mr, mg, mb)).isGreaterThan(240.0)
        assertThat(maxOf(mr, mg, mb) - minOf(mr, mg, mb)).isLessThan(6.0)
        assertThat(whiteShare).isGreaterThan(0.9)
        assertThat(inkSum / inkN).isLessThan(110.0)
    }

    @Test fun dimWarmNoisy() = check(125, 105, 62, 12, ScanFilter.ENHANCED)
    @Test fun veryDimWarmNoisy() = check(95, 80, 45, 10, ScanFilter.ENHANCED)
    @Test fun normalLight() = check(215, 205, 180, 4, ScanFilter.ENHANCED)
    @Test fun dimWarmGray() = check(125, 105, 62, 12, ScanFilter.GRAYSCALE)
}
