package com.adeelit.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.adeelit.pdf.core.pdf.engine.CompressEngine
import com.adeelit.pdf.core.pdf.params.CompressParams
import com.adeelit.pdf.core.pdf.params.CompressionLevel
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Random

/** Estimated sizes shown to the user must match what compressing really produces. */
class CompressAccuracyTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun photoPage(doc: PDDocument, seed: Long, w: Int, h: Int, q: Float) {
        val rnd = Random(seed)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        for (i in 0 until 400) {
            p.color = Color.rgb(rnd.nextInt(256), rnd.nextInt(256), rnd.nextInt(256))
            val x = rnd.nextInt(w); val y = rnd.nextInt(h)
            c.drawCircle(x.toFloat(), y.toFloat(), (20 + rnd.nextInt(w / 5)).toFloat(), p)
        }
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val n = rnd.nextInt(21) - 10
            val v = px[i]
            val r = (((v shr 16) and 0xFF) + n).coerceIn(0, 255); val g = (((v shr 8) and 0xFF) + n).coerceIn(0, 255); val b = ((v and 0xFF) + n).coerceIn(0, 255)
            px[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
        bmp.setHasAlpha(false) // a photo has no transparency (otherwise PDFBox adds a soft mask)
        val page = PDPage(PDRectangle.A4)
        doc.addPage(page)
        val img = JPEGFactory.createFromImage(doc, bmp, q)
        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
            cs.drawImage(img, 0f, 0f, PDRectangle.A4.width, PDRectangle.A4.height)
        }
        bmp.recycle()
    }

    private fun photoPdf(name: String, pages: Int, w: Int, h: Int, q: Float): File {
        PDFBoxResourceLoader.init(ctx)
        val f = File(ctx.cacheDir, name)
        PDDocument().use { doc ->
            for (i in 0 until pages) photoPage(doc, 100L + i, w, h, q)
            doc.save(f)
        }
        return f
    }

    private fun textPdf(name: String): File {
        PDFBoxResourceLoader.init(ctx)
        val f = File(ctx.cacheDir, name)
        PDDocument().use { doc ->
            for (p in 0 until 6) {
                val page = PDPage(PDRectangle.A4); doc.addPage(page)
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    cs.beginText(); cs.setFont(PDType1Font.HELVETICA, 11f); cs.setLeading(14f); cs.newLineAtOffset(40f, 800f)
                    for (l in 0 until 50) cs.showText("Line $l of page $p: the quick brown fox jumps over the lazy dog."); cs.newLine()
                    cs.endText()
                }
            }
            doc.save(f)
        }
        return f
    }

    private fun check(label: String, input: File) {
        val engine = CompressEngine(ctx)
        val analysis = runBlocking { engine.analyze(input, null) }
        Log.i("COMPRESS", "$label input=${input.length() / 1024}KB images=${analysis.imageCount} imageKB=${analysis.imageBytes / 1024} mostlyText=${analysis.mostlyText}")
        var worst = 0.0
        for (lv in listOf(CompressionLevel.LIGHT, CompressionLevel.RECOMMENDED, CompressionLevel.STRONG)) {
            val out = File(ctx.cacheDir, "cmp_${label}_${lv.name}.pdf")
            runBlocking { engine.process(CompressParams("t", input, out, lv)) { _, _ -> } }
            val est = analysis.estimatedSize.getValue(lv)
            val real = out.length()
            val err = Math.abs(est - real).toDouble() / real
            worst = maxOf(worst, err)
            val pages = PDDocument.load(out).use { it.numberOfPages }
            Log.i("COMPRESS", "$label ${lv.name}: estimated=${est / 1024}KB real=${real / 1024}KB err=${"%.1f".format(err * 100)}% pages=$pages saved=${100 - real * 100 / input.length()}%")
            assertEquals(PDDocument.load(input).use { it.numberOfPages }, pages)
            out.delete()
        }
        assertTrue("estimate off by ${worst * 100}%", worst < 0.2)
    }

    @Test
    fun photoPdfSizesAreMeasured() {
        val f = photoPdf("acc_photo.pdf", 3, 2480, 3508, 0.95f)
        check("photo", f)
        f.delete()
    }

    @Test
    fun mediumPhotoPdf() {
        val f = photoPdf("acc_med.pdf", 5, 1240, 1754, 0.9f)
        check("medium", f)
        f.delete()
    }

    @Test
    fun textPdfIsHonest() {
        val f = textPdf("acc_text.pdf")
        check("text", f)
        f.delete()
    }
}
