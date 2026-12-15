package com.adeelit.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.adeelit.pdf.core.pdf.engine.MergeEngine
import com.adeelit.pdf.core.pdf.engine.OrganizeEngine
import com.adeelit.pdf.core.pdf.engine.PageNumbersEngine
import com.adeelit.pdf.core.pdf.engine.PdfToImagesEngine
import com.adeelit.pdf.core.pdf.engine.PdfToWordEngine
import com.adeelit.pdf.core.pdf.engine.ProtectEngine
import com.adeelit.pdf.core.pdf.engine.RotateEngine
import com.adeelit.pdf.core.pdf.engine.SignEngine
import com.adeelit.pdf.core.pdf.engine.SplitEngine
import com.adeelit.pdf.core.pdf.engine.UnlockEngine
import com.adeelit.pdf.core.pdf.engine.WatermarkEngine
import com.adeelit.pdf.core.pdf.params.MergeParams
import com.adeelit.pdf.core.pdf.params.OrganizeParams
import com.adeelit.pdf.core.pdf.params.PageNumbersParams
import com.adeelit.pdf.core.pdf.params.PdfToImagesParams
import com.adeelit.pdf.core.pdf.params.PdfToWordParams
import com.adeelit.pdf.core.pdf.params.ProtectParams
import com.adeelit.pdf.core.pdf.params.RotateParams
import com.adeelit.pdf.core.pdf.params.RotationAngle
import com.adeelit.pdf.core.pdf.params.RotationTargetPages
import com.adeelit.pdf.core.pdf.params.SignParams
import com.adeelit.pdf.core.pdf.params.SplitMode
import com.adeelit.pdf.core.pdf.params.SplitParams
import com.adeelit.pdf.core.pdf.params.UnlockParams
import com.adeelit.pdf.core.pdf.params.WatermarkParams
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Every PDF tool on the owner's own PDFs (files/pdf folder): output opens, page count is right,
 * size budget from AGENTS.md holds (output <= input x 1.05 + 50 KB for the editing tools).
 */
class AllToolsRealPdfTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val dir get() = File(ctx.getExternalFilesDir(null), "pdf")
    private val work by lazy { File(ctx.cacheDir, "alltools").apply { deleteRecursively(); mkdirs() } }
    private val noProgress: (Int, String) -> Unit = { _, _ -> }

    @Before fun init() { PDFBoxResourceLoader.init(ctx) }

    private fun pages(f: File, pw: String? = null): Int =
        (if (pw == null) PDDocument.load(f, MemoryUsageSetting.setupTempFileOnly()) else PDDocument.load(f, pw, MemoryUsageSetting.setupTempFileOnly())).use { it.numberOfPages }

    private fun budget(name: String, input: Long, output: File) {
        val max = (input * 1.05 + 50 * 1024).toLong()
        Log.i("ALLTOOLS", "  $name size ${output.length() / 1024}KB (input ${input / 1024}KB, max ${max / 1024}KB)")
        assertTrue("$name over budget: ${output.length()} > $max", output.length() <= max)
    }

    private fun timed(name: String, block: () -> Unit) {
        val t = System.currentTimeMillis()
        block()
        Log.i("ALLTOOLS", "OK $name ${System.currentTimeMillis() - t}ms")
    }

    private fun sampleSignature(): Bitmap {
        val b = Bitmap.createBitmap(400, 150, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint().apply { color = Color.BLACK; strokeWidth = 6f; isAntiAlias = true; style = Paint.Style.STROKE }
        c.drawLine(20f, 100f, 120f, 30f, p); c.drawLine(120f, 30f, 200f, 110f, p); c.drawLine(200f, 110f, 380f, 40f, p)
        return b
    }

    private fun runOn(file: File) {
        val tag = file.nameWithoutExtension
        val n = pages(file)
        val size = file.length()
        Log.i("ALLTOOLS", "=== $tag pages=$n size=${size / 1024}KB")

        timed("$tag rotate all 90") {
            val out = File(work, "${tag}_rot.pdf")
            runBlocking { RotateEngine(ctx).process(RotateParams("r", file, out, RotationAngle.CLOCKWISE_90, RotationTargetPages.ALL), noProgress) }
            assertEquals(n, pages(out)); budget("rotate", size, out)
            PDDocument.load(out).use { assertEquals(90, it.getPage(0).rotation % 360) }
        }
        timed("$tag rotate odd custom") {
            val out = File(work, "${tag}_rot2.pdf")
            runBlocking { RotateEngine(ctx).process(RotateParams("r2", file, out, RotationAngle.DEGREES_180, RotationTargetPages.ODD), noProgress) }
            assertEquals(n, pages(out)); budget("rotate-odd", size, out)
        }
        timed("$tag watermark") {
            val out = File(work, "${tag}_wm.pdf")
            runBlocking { WatermarkEngine(ctx).process(WatermarkParams(inputFile = file, outputFile = out, text = "TEST"), noProgress) }
            assertEquals(n, pages(out)); budget("watermark", size, out)
        }
        timed("$tag page numbers") {
            val out = File(work, "${tag}_pn.pdf")
            runBlocking { PageNumbersEngine(ctx).process(PageNumbersParams(inputFile = file, outputFile = out), noProgress) }
            assertEquals(n, pages(out)); budget("pagenumbers", size, out)
        }
        timed("$tag sign") {
            val out = File(work, "${tag}_sign.pdf")
            runBlocking { SignEngine(ctx).process(SignParams(inputFile = file, outputFile = out, signatureBitmap = sampleSignature()), noProgress) }
            assertEquals(n, pages(out)); budget("sign", size, out)
        }
        if (n >= 2) {
            timed("$tag organize reverse") {
                val out = File(work, "${tag}_org.pdf")
                runBlocking { OrganizeEngine(ctx).process(OrganizeParams("o", file, out, (n - 1 downTo 0).toList()), noProgress) }
                assertEquals(n, pages(out)); budget("organize", size, out)
            }
            timed("$tag organize delete first") {
                val out = File(work, "${tag}_org2.pdf")
                runBlocking { OrganizeEngine(ctx).process(OrganizeParams("o2", file, out, (1 until n).toList()), noProgress) }
                assertEquals(n - 1, pages(out)); budget("organize-delete", size, out)
            }
            timed("$tag split every page ranges") {
                val d = File(work, "${tag}_split").apply { mkdirs() }
                runBlocking { SplitEngine(ctx).process(SplitParams("s", file, d, SplitMode.CUSTOM_RANGES, customRanges = "1-2"), noProgress) }
                val outs = d.listFiles { f -> f.extension == "pdf" }.orEmpty()
                assertTrue("split made files", outs.isNotEmpty())
                assertEquals(2, outs.sumOf { pages(it) })
                outs.forEach { assertTrue("split part not bigger than the whole", it.length() <= size * 1.05 + 50 * 1024) }
            }
            timed("$tag merge self x2") {
                val out = File(work, "${tag}_merge.pdf")
                runBlocking { MergeEngine(ctx).process(MergeParams("m", listOf(file, file), out), noProgress) }
                assertEquals(n * 2, pages(out))
                assertTrue("merge ${out.length()} vs 2x$size", out.length() <= size * 2 * 1.05 + 50 * 1024)
            }
        }
        timed("$tag protect then unlock") {
            val prot = File(work, "${tag}_prot.pdf")
            runBlocking { ProtectEngine(ctx).process(ProtectParams("p", file, prot, ownerPassword = "Test1234", userPassword = "Test1234"), noProgress) }
            assertEquals(n, pages(prot, "Test1234")); budget("protect", size, prot)
            val failedWithout = try { pages(prot); false } catch (e: Exception) { true }
            assertTrue("protected file must need a password", failedWithout)
            val un = File(work, "${tag}_unl.pdf")
            runBlocking { UnlockEngine(ctx).process(UnlockParams("u", prot, un, "Test1234"), noProgress) }
            assertEquals(n, pages(un)); budget("unlock", size, un)
        }
        timed("$tag pdf to images (first 2 pages)") {
            val d = File(work, "${tag}_img").apply { mkdirs() }
            runBlocking { PdfToImagesEngine(ctx).process(PdfToImagesParams("i", file, d, selectedPages = setOf(0, minOf(1, n - 1))), noProgress) }
            val imgs = d.listFiles().orEmpty()
            assertTrue("images made", imgs.isNotEmpty())
            imgs.forEach { assertTrue("image not empty", it.length() > 1000) }
        }
        if (n <= 10) {
            timed("$tag pdf to word") {
                val out = File(work, "${tag}_word.docx")
                runBlocking { PdfToWordEngine(ctx).process(PdfToWordParams("w", file, out), noProgress) }
                assertTrue("docx made", out.length() > 1000)
            }
        }
    }

    @Test fun scan1() = runOn(File(dir, "scan1.pdf"))
    @Test fun scan2() = runOn(File(dir, "scan2.pdf"))
    @Test fun bigImage() = runOn(File(dir, "img22.pdf"))
    @Test fun book725Pages() = runOn(File(dir, "book15.pdf"))

    @Test
    fun mergeMixed() {
        val files = listOf("scan1.pdf", "scan2.pdf", "img22.pdf", "book15.pdf").map { File(dir, it) }
        val sets = listOf(files.take(3), listOf(files[3], files[0]), listOf(files[3], files[2]))
        for ((i, set) in sets.withIndex()) {
            val out = File(work, "mix_$i.pdf")
            val t0 = System.currentTimeMillis()
            runBlocking { MergeEngine(ctx).process(MergeParams("mx", set, out), noProgress) }
            val sum = set.sumOf { it.length() }
            val expectedPages = set.sumOf { pages(it) }
            Log.i("ALLTOOLS", "MERGE set$i inputs=${sum / 1024}KB output=${out.length() / 1024}KB ratio=${"%.3f".format(out.length().toDouble() / sum)} pages=${pages(out)}/$expectedPages time=${System.currentTimeMillis() - t0}ms")
            assertEquals(expectedPages, pages(out))
        }
    }

    @Test
    fun mergeOverheadProbe() {
        val book = File(dir, "book15.pdf"); val scan = File(dir, "scan1.pdf")
        val out = File(work, "probe_merge.pdf")
        runBlocking { MergeEngine(ctx).process(MergeParams("mp", listOf(book, scan), out), noProgress) }
        Log.i("ALLTOOLS", "PROBE merged=${out.length() / 1024}KB (book ${book.length() / 1024} + scan ${scan.length() / 1024})")
        // 1) plain load + save of the merged file
        val again = File(work, "probe_again.pdf")
        PDDocument.load(out, MemoryUsageSetting.setupTempFileOnly()).use { it.save(again) }
        Log.i("ALLTOOLS", "PROBE resaved=${again.length() / 1024}KB")
        // 2) what does the first page of book vs of the merged file hold
        fun describe(f: File, idx: Int): String = PDDocument.load(f, MemoryUsageSetting.setupTempFileOnly()).use { d ->
            val pg = d.getPage(idx)
            val keys = pg.cosObject.keySet().joinToString(",") { it.name }
            val res = pg.resources?.cosObject
            "keys=[$keys] resKeys=[${res?.keySet()?.joinToString(",") { it.name }}] fonts=${pg.resources?.fontNames?.count()}"
        }
        Log.i("ALLTOOLS", "PROBE book p0: " + describe(book, 0))
        Log.i("ALLTOOLS", "PROBE merged p0: " + describe(out, 0))
        PDDocument.load(book, MemoryUsageSetting.setupTempFileOnly()).use { d -> Log.i("ALLTOOLS", "PROBE book catalog keys=" + d.documentCatalog.cosObject.keySet().joinToString(",") { it.name }) }
        PDDocument.load(out, MemoryUsageSetting.setupTempFileOnly()).use { d -> Log.i("ALLTOOLS", "PROBE merged catalog keys=" + d.documentCatalog.cosObject.keySet().joinToString(",") { it.name }) }
    }

    @Test
    fun imagesToPdfAndOcr() {
        val photos = File(ctx.getExternalFilesDir(null), "real").listFiles { f -> f.extension == "jpg" && !f.name.contains("_src") }.orEmpty().sortedBy { it.name }
        assertTrue("real photos present", photos.size >= 3)
        val out = File(work, "photos.pdf")
        val t0 = System.currentTimeMillis()
        runBlocking { com.adeelit.pdf.core.pdf.engine.ImagesToPdfEngine(ctx).process(com.adeelit.pdf.core.pdf.params.ImagesToPdfParams("ip", photos, out), noProgress) }
        val inputKb = photos.sumOf { it.length() } / 1024
        val perPage = out.length() / 1024 / photos.size
        Log.i("ALLTOOLS", "IMAGES2PDF ${photos.size} photos input=${inputKb}KB output=${out.length() / 1024}KB perPage=${perPage}KB pages=${pages(out)} time=${System.currentTimeMillis() - t0}ms")
        assertEquals(photos.size, pages(out))
        assertTrue("average per page must be <= 400 KB, was $perPage", perPage <= 400)

        val txt = File(work, "ocr_out.pdf")
        val t1 = System.currentTimeMillis()
        runBlocking { com.adeelit.pdf.core.pdf.engine.OcrEngine(ctx).process(com.adeelit.pdf.core.pdf.params.OcrParams("oc", File(dir, "scan2.pdf"), txt), noProgress) }
        Log.i("ALLTOOLS", "OCR scan2 -> ${txt.name} ${txt.length() / 1024}KB time=${System.currentTimeMillis() - t1}ms")
        assertTrue("ocr output exists", txt.exists() && txt.length() > 0)
    }
}