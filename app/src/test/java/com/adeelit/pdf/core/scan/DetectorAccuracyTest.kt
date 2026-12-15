package com.adeelit.pdf.core.scan

import com.adeelit.pdf.core.scan.SceneFactory.Desk
import org.junit.Assert.assertTrue
import org.junit.Test

/** Measures how well the detector finds a sheet of paper in fake photos with a known answer. */
class DetectorAccuracyTest {

    private class Result(val desk: Desk, val found: Boolean, val iou: Float, val cornerErr: Float, val confidence: Float)

    private fun run(desk: Desk, count: Int, refine: Boolean = true): List<Result> = (1..count).map { i ->
        val scene = SceneFactory.make(seed = desk.ordinal * 1000L + i, desk = desk)
        val d = DocumentDetector.detectDetailed(scene.luma, scene.w, scene.h)
        if (d == null) Result(desk, false, 0f, 1f, 0f)
        else Result(
            desk, true,
            SceneFactory.iou(d.quad, scene.truth, scene.w, scene.h),
            SceneFactory.cornerError(d.quad, scene.truth, scene.w, scene.h),
            d.confidence
        )
    }

    @Test
    fun report() {
        val sb = StringBuilder()
        for (desk in Desk.values()) {
            val r = run(desk, 60)
            val found = r.count { it.found }
            val good = r.count { it.found && it.iou >= 0.93f && it.cornerErr <= 0.03f }
            val bad = r.count { it.found && (it.iou < 0.85f) && it.confidence >= 0.6f }
            val ious = r.filter { it.found }.map { it.iou }.sorted()
            val median = if (ious.isEmpty()) 0f else ious[ious.size / 2]
            val bar = if (desk == Desk.WHITE_DESK) 0.88f else 0.95f
            assertTrue("median IoU on ${desk.name} was $median", median >= bar)
            assertTrue("${desk.name}: $bad confident wrong detections", bad <= 6)
            sb.append("ACCURACY desk=${desk.name} found=$found/60 good=$good/60 confidentButWrong=$bad medianIoU=${"%.3f".format(median)}\n")
        }
        println(sb)
        java.io.File("build/accuracy_report.txt").apply { parentFile?.mkdirs() }.writeText(sb.toString())
    }
}