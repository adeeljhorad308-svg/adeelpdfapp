package com.adeelit.pdf.core.scan

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Live-preview frames from a screen recording of the app (notebook on a floral bedspread, beige floor at the
 * top right). Before the fix the outline ran into the bright floor and reached the corner of the frame.
 */
class VideoFramesProbeTest {
    private fun detect(ms: Int): DocumentDetector.Detection {
        val luma = javaClass.getResourceAsStream("/scan/vid_ours_$ms.l150x200")!!.readBytes()
        return DocumentDetector.detectDetailed(luma, 150, 200)!!
    }

    @Test
    fun outlineStaysOnThePageInSteadyFrames() {
        for (ms in listOf(33500, 34000, 34500)) {
            val d = detect(ms)
            assertThat(d.complete).isTrue()
            assertThat(d.quad.tr.x).isIn(com.google.common.collect.Range.closed(0.70f, 0.88f))
            assertThat(d.quad.tr.y).isLessThan(0.15f)
            assertThat(d.quad.br.x).isLessThan(0.88f)
        }
    }

    @Test
    fun outlineIsFoundEvenWhileTheCameraIsStillMoving() {
        for (ms in listOf(32000, 32500, 33000)) {
            val d = detect(ms)
            assertThat(d.complete).isTrue()
            assertThat(d.quad.tr.x).isLessThan(0.93f)
        }
    }
}
