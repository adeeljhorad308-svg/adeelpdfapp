package com.adeelit.pdf.core.scan

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class DocumentDetectorTest {

    private val w = 180
    private val h = 240

    /** Paper (with some "text" lines) of brightness [paper] on a [background] drawn as a rotated rectangle. */
    private fun scene(
        cx: Float, cy: Float, halfW: Float, halfH: Float, degrees: Float,
        paper: Int = 225, background: Int = 90, withText: Boolean = true
    ): ByteArray {
        val rad = Math.toRadians(degrees.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val data = ByteArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val dx = x - cx
                val dy = y - cy
                val u = dx * c + dy * s
                val v = -dx * s + dy * c
                var value = background
                if (abs(u) <= halfW && abs(v) <= halfH) {
                    value = paper
                    if (withText && abs(u) < halfW - 8 && abs(v) < halfH - 8 && ((v + halfH).toInt() / 6) % 3 == 0) {
                        value = 70
                    }
                }
                data[y * w + x] = value.toByte()
            }
        }
        return data
    }

    private fun assertCorner(actual: Corner, expectedX: Float, expectedY: Float, tolerance: Float = 0.05f) {
        assertThat(abs(actual.x - expectedX / (w - 1))).isLessThan(tolerance)
        assertThat(abs(actual.y - expectedY / (h - 1))).isLessThan(tolerance)
    }

    @Test
    fun findsAxisAlignedPaper() {
        val quad = DocumentDetector.detect(scene(90f, 120f, 60f, 85f, 0f), w, h)
        assertThat(quad).isNotNull()
        assertCorner(quad!!.tl, 30f, 35f)
        assertCorner(quad.tr, 150f, 35f)
        assertCorner(quad.br, 150f, 205f)
        assertCorner(quad.bl, 30f, 205f)
    }

    @Test
    fun findsSlightlyRotatedPaper() {
        val quad = DocumentDetector.detect(scene(90f, 120f, 55f, 80f, 8f), w, h)
        assertThat(quad).isNotNull()
        // Rotating 8 degrees clockwise keeps the top-left corner above-left of the bottom-left one.
        assertThat(quad!!.tl.y).isLessThan(quad.tr.y + 0.2f)
        assertThat(quad.tl.x).isLessThan(quad.tr.x)
        assertThat(quad.bl.y).isGreaterThan(quad.tl.y)
        assertThat(quad.br.x).isGreaterThan(quad.bl.x)
    }

    @Test
    fun findsWhitePaperOnLightTable() {
        val quad = DocumentDetector.detect(scene(90f, 120f, 60f, 85f, 0f, paper = 235, background = 170), w, h)
        assertThat(quad).isNotNull()
        assertCorner(quad!!.tl, 30f, 35f, tolerance = 0.08f)
        assertCorner(quad.br, 150f, 205f, tolerance = 0.08f)
    }

    @Test
    fun returnsNullForPlainBackground() {
        val flat = ByteArray(w * h) { 120.toByte() }
        assertThat(DocumentDetector.detect(flat, w, h)).isNull()
    }

    @Test
    fun returnsNullForTinyInput() {
        assertThat(DocumentDetector.detect(ByteArray(100), 10, 10)).isNull()
    }

    @Test
    fun quadShiftMeasuresLargestCornerMovement() {
        val moved = DocQuad.FULL.copy(br = Corner(0.9f, 1f))
        assertThat(DocQuad.FULL.maxShift(moved)).isWithin(0.0001f).of(0.1f)
    }

    @Test
    fun sharpnessIsHigherForCrispEdges() {
        val crisp = ByteArray(64 * 64) { i -> if ((i % 64 / 4 + i / 64 / 4) % 2 == 0) 20 else 230.toByte() }
        val blurry = ByteArray(64 * 64) { 128.toByte() }
        assertThat(ImageSharpness.laplacianVariance(crisp, 64, 64))
            .isGreaterThan(ImageSharpness.laplacianVariance(blurry, 64, 64) + 100f)
    }

    @Test
    fun realPaperHasHighConfidenceAndIsComplete() {
        val found = DocumentDetector.detectDetailed(scene(90f, 120f, 60f, 85f, 0f), w, h)
        assertThat(found).isNotNull()
        assertThat(found!!.confidence).isAtLeast(0.72f)
        assertThat(found.areaFraction).isAtLeast(0.30f)
        assertThat(found.complete).isTrue()
    }

    @Test
    fun softLampGlowIsNotTrustedAsDocument() {
        // A bright, blurry spot of light on a dark wall: bright but with no real outline.
        val data = ByteArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            val dx = (x - 90f) / 70f
            val dy = (y - 100f) / 70f
            val v = 40 + 180 * kotlin.math.exp(-(dx * dx + dy * dy).toDouble()).toFloat()
            data[y * w + x] = v.toInt().coerceIn(0, 255).toByte()
        }
        val found = DocumentDetector.detectDetailed(data, w, h)
        assertThat(found == null || found.confidence < 0.72f).isTrue()
    }

    @Test
    fun noiseIsNotADocument() {
        val rnd = java.util.Random(7)
        val data = ByteArray(w * h) { (90 + rnd.nextInt(60)).toByte() }
        val found = DocumentDetector.detectDetailed(data, w, h)
        assertThat(found == null || found.confidence < 0.72f).isTrue()
    }

    @Test
    fun paperCutByTheFrameIsNotComplete() {
        val found = DocumentDetector.detectDetailed(scene(90f, 120f, 110f, 85f, 0f), w, h)
        if (found != null) assertThat(found.complete).isFalse()
    }}
