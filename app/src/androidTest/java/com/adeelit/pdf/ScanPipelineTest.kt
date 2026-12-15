package com.adeelit.pdf

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.adeelit.pdf.core.scan.DocQuad
import com.adeelit.pdf.core.scan.ScanFilter
import com.adeelit.pdf.core.scan.ScanImageProcessor
import com.adeelit.pdf.core.scan.ScanPage
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.Random
import kotlin.math.abs
import kotlin.math.max

/**
 * Photographs (draws) a text page lying on different desks, runs the real scanner pipeline on it and
 * stores the results in the app's external files folder so they can be looked at. Log tag: SCANPIPE.
 */
@RunWith(AndroidJUnit4::class)
class ScanPipelineTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val out by lazy { File(context.getExternalFilesDir(null), "scanpipe").apply { deleteRecursively(); mkdirs() } }

    private fun paperBitmap(seed: Long): Bitmap {
        val w = 1240
        val h = 1754
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(244, 242, 234))
        val rnd = Random(seed)
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(25, 25, 30); textSize = 64f; isFakeBoldText = true }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(45, 45, 50); textSize = 34f }
        c.drawText("Quarterly Report ${2020 + rnd.nextInt(6)}", 110f, 150f, title)
        val words = listOf("document", "scanner", "paper", "table", "result", "student", "account", "balance", "total", "course", "marks", "signature", "date", "name")
        var y = 230f
        while (y < h - 140) {
            val line = (0 until 9).joinToString(" ") { words[rnd.nextInt(words.size)] }
            c.drawText(line, 110f, y, body)
            y += 52f
            if (rnd.nextInt(9) == 0) y += 40f
        }
        val rule = Paint().apply { color = Color.rgb(60, 60, 60); strokeWidth = 3f }
        c.drawLine(110f, 175f, w - 110f, 175f, rule)
        return bmp
    }

    private fun scene(index: Int, desk: Int): Pair<File, DocQuad> {
        val sw = 3000
        val sh = 4000
        val bmp = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rnd = Random(index * 77L + desk)
        // desk surface
        when (desk) {
            0 -> { // wood
                c.drawColor(Color.rgb(120, 82, 50))
                val p = Paint()
                for (i in 0 until 320) {
                    p.color = Color.rgb(100 + rnd.nextInt(45), 66 + rnd.nextInt(35), 38 + rnd.nextInt(25))
                    p.strokeWidth = 4f + rnd.nextInt(14)
                    val yy = rnd.nextInt(sh).toFloat()
                    c.drawLine(0f, yy, sw.toFloat(), yy + rnd.nextInt(60) - 30, p)
                }
            }
            1 -> c.drawColor(Color.rgb(176, 178, 180)) // light grey desk
            else -> { // dark desk with a phone and a pen
                c.drawColor(Color.rgb(48, 52, 56))
                val p = Paint().apply { color = Color.rgb(20, 20, 24) }
                c.drawRoundRect(2100f, 3000f, 2900f, 3900f, 60f, 60f, p)
                p.color = Color.rgb(200, 40, 40)
                p.strokeWidth = 40f
                c.drawLine(200f, 3500f, 1500f, 3800f, p)
            }
        }
        // sheet corners with perspective and rotation
        val angle = Math.toRadians((rnd.nextDouble() - 0.5) * 30)
        val cx = sw / 2f + (rnd.nextFloat() - 0.5f) * 200f
        val cy = sh / 2f + (rnd.nextFloat() - 0.5f) * 200f
        val halfW = 1150f
        val halfH = 1630f
        val tilt = (rnd.nextFloat() - 0.5f) * 0.14f
        val pts = listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f).map { (u, v) ->
            val persp = 1f + tilt * v
            val x = u * halfW * persp
            val y = v * halfH * persp
            val rx = (x * Math.cos(angle) - y * Math.sin(angle)).toFloat()
            val ry = (x * Math.sin(angle) + y * Math.cos(angle)).toFloat()
            (cx + rx) to (cy + ry)
        }
        val dst = floatArrayOf(pts[0].first, pts[0].second, pts[1].first, pts[1].second, pts[2].first, pts[2].second, pts[3].first, pts[3].second)
        // soft shadow
        val shadowPath = Path().apply {
            moveTo(dst[0] + 40, dst[1] + 50); lineTo(dst[2] + 60, dst[3] + 50); lineTo(dst[4] + 60, dst[5] + 70); lineTo(dst[6] + 40, dst[7] + 70); close()
        }
        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 0, 0, 0); maskFilter = BlurMaskFilter(45f, BlurMaskFilter.Blur.NORMAL) }
        c.drawPath(shadowPath, sp)
        val paper = paperBitmap(index * 13L)
        val m = Matrix()
        val src = floatArrayOf(0f, 0f, paper.width.toFloat(), 0f, paper.width.toFloat(), paper.height.toFloat(), 0f, paper.height.toFloat())
        m.setPolyToPoly(src, 0, dst, 0, 4)
        c.drawBitmap(paper, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        // lamp gradient and sensor noise
        val noise = Paint()
        for (i in 0 until 60000) {
            noise.color = Color.argb(28, 0, 0, 0)
            c.drawPoint(rnd.nextInt(sw).toFloat(), rnd.nextInt(sh).toFloat(), noise)
        }
        val file = File(out, "scene_${index}_$desk.jpg")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bmp.recycle()
        paper.recycle()
        fun n(i: Int) = com.adeelit.pdf.core.scan.Corner(dst[i] / (sw - 1), dst[i + 1] / (sh - 1))
        return file to DocQuad(n(0), n(2), n(4), n(6))
    }

    @Test
    fun scanRealisticScenes() = runBlocking {
        val processor = ScanImageProcessor(context)
        var idx = 0
        for (desk in 0..2) {
            for (k in 0 until 2) {
                idx++
                val (file, truth) = scene(idx, desk)
                val started = System.currentTimeMillis()
                val captured = processor.importImage(Uri.fromFile(file), File(out, "src_$idx.jpg"))
                val q = captured.quad
                val err = if (q == null) -1f else q.toList().zip(truth.toList()).maxOf { (a, b) -> max(abs(a.x - b.x) * 3000f, abs(a.y - b.y) * 4000f) } / 4000f
                val page = ScanPage("p$idx", captured.file, q ?: DocQuad.INSET, ScanFilter.ENHANCED)
                val bmp = processor.render(page, 1700)
                FileOutputStream(File(out, "result_$idx.jpg")).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                Log.i("SCANPIPE", "scene=$idx desk=$desk sure=${captured.sure} detected=${q != null} maxCornerErr=${"%.3f".format(err)} of height; size=${bmp.width}x${bmp.height}; ms=${System.currentTimeMillis() - started}")
                // How long does one live-preview detection take on this phone (frames are about 150 x 200)?
                val live = android.graphics.BitmapFactory.decodeFile(captured.file.absolutePath)
                val small = Bitmap.createScaledBitmap(live, 150, 200, true)
                val px = IntArray(150 * 200)
                small.getPixels(px, 0, 150, 0, 0, 150, 200)
                val luma = ByteArray(px.size) { (((px[it] shr 16) and 0xFF) * 0.299f + ((px[it] shr 8) and 0xFF) * 0.587f + (px[it] and 0xFF) * 0.114f).toInt().toByte() }
                com.adeelit.pdf.core.scan.DocumentDetector.detectDetailed(luma, 150, 200, fast = true) // warm up
                val times = (0 until 90).map {
                    val a = System.nanoTime()
                    com.adeelit.pdf.core.scan.DocumentDetector.detectDetailed(luma, 150, 200, fast = true)
                    (System.nanoTime() - a) / 1_000_000
                }
                val d = com.adeelit.pdf.core.scan.DocumentDetector.detectDetailed(luma, 150, 200, fast = true)
                Log.i("SCANPIPE", "scene=$idx LIVE detect (fast) first15=${times.take(15).average().toInt()}ms last15=${times.takeLast(15).average().toInt()}ms found=${d != null} conf=${d?.confidence} area=${d?.areaFraction}")
                live.recycle(); small.recycle()
                bmp.recycle()
                file.delete()
            }
        }
    }
}
