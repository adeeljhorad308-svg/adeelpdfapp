package com.adeelit.pdf.core.scan

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** The live-preview ("fast") mode must give practically the same outline as the full mode on real frames. */
class FastModeTest {
    private fun frame(name: String, w: Int, h: Int): ByteArray = javaClass.getResourceAsStream("/scan/$name")!!.readBytes().also { assertThat(it.size).isEqualTo(w * h) }

    @Test
    fun fastModeAgreesWithFullModeOnRealFrames() {
        val frames = listOf(
            Triple("floral_u1.l165x220", 165, 220), Triple("floral_u2.l165x220", 165, 220), Triple("floral_u3.l165x220", 165, 220),
            Triple("live_v1.l165x220", 165, 220), Triple("live_v2.l165x220", 165, 220), Triple("live_v3.l165x220", 165, 220),
            Triple("vid_ours_33500.l150x200", 150, 200), Triple("vid_ours_34000.l150x200", 150, 200), Triple("vid_ours_34500.l150x200", 150, 200)
        )
        for ((name, w, h) in frames) {
            val luma = frame(name, w, h)
            val full = DocumentDetector.detectDetailed(luma, w, h)!!
            val fast = DocumentDetector.detectDetailed(luma, w, h, fast = true)!!
            println("FAST $name shift=${full.quad.maxShift(fast.quad)} conf=${fast.confidence}")
            assertThat(full.quad.maxShift(fast.quad)).isLessThan(0.04f)
            assertThat(fast.complete).isEqualTo(full.complete)
        }
    }
}
