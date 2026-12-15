package com.adeelit.pdf.core.scan

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ImageEnhancerTest {

    private val w = 160
    private val h = 200

    /** Yellowish paper with a shadow gradient and dark text lines. */
    private fun shadowedPage(): Pair<IntArray, BooleanArray> {
        val px = IntArray(w * h)
        val isText = BooleanArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val light = 0.55f + 0.45f * (1f - x / w.toFloat()) // left side bright, right side in shadow
                val text = (y / 5) % 4 == 0 && x in 20..140
                var r = 235 * light
                var g = 225 * light
                var b = 190 * light
                if (text) {
                    r *= 0.2f; g *= 0.2f; b *= 0.2f
                }
                px[y * w + x] = (0xFF shl 24) or (r.toInt() shl 16) or (g.toInt() shl 8) or b.toInt()
                isText[y * w + x] = text
            }
        }
        return px to isText
    }

    private fun channel(p: Int, shift: Int) = (p shr shift) and 0xFF

    @Test
    fun enhancedMakesPaperWhiteEvenInShadow() {
        val (px, isText) = shadowedPage()
        ImageEnhancer.apply(px, w, h, ScanFilter.ENHANCED)
        var paperMin = 255
        for (i in px.indices) {
            val x = i % w
            val y = i / w
            if (!isText[i] && x in 10..150 && y in 10..190 && (y / 5) % 4 != 0 && (y / 5) % 4 != 1) {
                paperMin = minOf(paperMin, channel(px[i], 16), channel(px[i], 8), channel(px[i], 0))
            }
        }
        assertThat(paperMin).isAtLeast(225)
    }

    @Test
    fun enhancedKeepsTextDark() {
        val (px, isText) = shadowedPage()
        ImageEnhancer.apply(px, w, h, ScanFilter.ENHANCED)
        var darkest = 0
        var count = 0
        for (i in px.indices) {
            val x = i % w
            if (isText[i] && x in 40..120 && (i / w) % 5 == 2) {
                darkest = maxOf(darkest, channel(px[i], 8))
                count++
            }
        }
        assertThat(count).isGreaterThan(0)
        assertThat(darkest).isAtMost(110)
    }

    @Test
    fun blackAndWhiteProducesOnlyBlackOrWhiteForClearTextAndPaper() {
        val (px, isText) = shadowedPage()
        ImageEnhancer.apply(px, w, h, ScanFilter.BLACK_WHITE)
        val i = (2 * w) + 60 // a text pixel row (y = 2 is inside the first text band)
        assertThat(isText[0 * w + 60]).isTrue()
        assertThat(channel(px[0 * w + 60], 8)).isAtMost(20)
        assertThat(channel(px[(7 * w) + 60], 8)).isAtLeast(235)
        assertThat(i).isGreaterThan(0)
    }

    @Test
    fun originalLeavesPixelsUntouched() {
        val (px, _) = shadowedPage()
        val copy = px.copyOf()
        ImageEnhancer.apply(px, w, h, ScanFilter.ORIGINAL)
        assertThat(px).isEqualTo(copy)
    }

    @Test
    fun brightnessAdjustMakesPixelsLighterAndZeroChangesNothing() {
        val px = IntArray(4) { (0xFF shl 24) or (100 shl 16) or (100 shl 8) or 100 }
        val same = px.copyOf()
        ImageEnhancer.adjust(same, 0, 0)
        assertThat(same).isEqualTo(px)
        ImageEnhancer.adjust(px, 20, 0)
        assertThat((px[0] shr 8) and 0xFF).isGreaterThan(100)
    }}
