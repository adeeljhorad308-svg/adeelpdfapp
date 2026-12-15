package com.adeelit.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.adeelit.pdf.core.scan.DocQuad
import com.adeelit.pdf.core.scan.ScanFilter
import com.adeelit.pdf.core.scan.ScanImageProcessor
import com.adeelit.pdf.core.scan.ScanPage
import com.adeelit.pdf.core.scan.ScanPdfWriter
import com.adeelit.pdf.core.scan.ScanQuality
import com.adeelit.pdf.core.scan.ScanSizePlanner
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.Random

/**
 * Builds scans of 20, 120 and 200 noisy "phone photo" pages and checks the finished PDF stays
 * inside the size budget. Sizes are printed to logcat with the tag SCANSIZE.
 */
@RunWith(AndroidJUnit4::class)
class ScanBigPdfTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dir by lazy { File(context.cacheDir, "scan_big_test").apply { deleteRecursively(); mkdirs() } }

    /** A text-like page with paper texture, shadow gradient and sensor noise: a worst case for JPEG size. */
    private fun makeSource(seed: Long): File {
        val w = 2400
        val h = 3200
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(228, 222, 205))
        val paint = Paint().apply { color = Color.rgb(40, 40, 40); textSize = 46f; isAntiAlias = true }
        val rnd = Random(seed)
        var y = 140f
        while (y < h - 100) {
            canvas.drawText("Lorem ipsum dolor sit amet consectetur ${rnd.nextInt(99999)} adipiscing elit sed do eiusmod", 120f, y, paint)
            y += 72f
        }
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val p = px[i]
            val x = i % w
            val shade = 0.72f + 0.28f * (1f - x / w.toFloat())
            val n = rnd.nextInt(25) - 12
            val r = (((p shr 16) and 0xFF) * shade + n).toInt().coerceIn(0, 255)
            val g = (((p shr 8) and 0xFF) * shade + n).toInt().coerceIn(0, 255)
            val b = ((p and 0xFF) * shade + n).toInt().coerceIn(0, 255)
            px[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
        val file = File(dir, "src_$seed.jpg")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        bmp.recycle()
        return file
    }

    private fun run(pageCount: Int, quality: ScanQuality, filter: ScanFilter, sources: List<File>): Long = runBlocking {
        val processor = ScanImageProcessor(context)
        val writer = ScanPdfWriter(context)
        val outFiles = ArrayList<File>()
        val started = System.currentTimeMillis()
        repeat(pageCount) { i ->
            val page = ScanPage("p$i", sources[i % sources.size], DocQuad.FULL, filter)
            val out = File(dir, "out_${quality.name}_${pageCount}_$i.jpg")
            processor.renderToFile(page, out, quality, pageCount)
            outFiles += out
        }
        val pdf = File(dir, "scan_${quality.name}_$pageCount.pdf")
        writer.write(outFiles, pdf) { }
        val size = pdf.length()
        val secs = (System.currentTimeMillis() - started) / 1000
        Log.i("SCANSIZE", "pages=$pageCount quality=${quality.name} filter=${filter.name} pdfBytes=$size perPageKB=${size / pageCount / 1024} totalMB=${size / 1024 / 1024} seconds=$secs")
        outFiles.forEach { it.delete() }
        size
    }

    @Test
    fun bigScansStayInsideTheBudget() {
        val sources = (1L..4L).map { makeSource(it) }
        val twenty = run(20, ScanQuality.BALANCED, ScanFilter.ENHANCED, sources)
        assertTrue("20 pages balanced too big: $twenty", twenty <= 20 * 330_000L)

        val hundredTwenty = run(120, ScanQuality.BALANCED, ScanFilter.ENHANCED, sources)
        assertTrue("120 pages too big: $hundredTwenty", hundredTwenty <= ScanSizePlanner.TOTAL_BUDGET_BYTES)

        val twoHundredHigh = run(200, ScanQuality.HIGH, ScanFilter.ORIGINAL, sources)
        assertTrue("200 pages high too big: $twoHundredHigh", twoHundredHigh <= ScanSizePlanner.TOTAL_BUDGET_BYTES)
    }
}
