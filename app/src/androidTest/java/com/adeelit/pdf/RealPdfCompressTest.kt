package com.adeelit.pdf

import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.adeelit.pdf.core.pdf.engine.CompressEngine
import com.adeelit.pdf.core.pdf.params.CompressParams
import com.adeelit.pdf.core.pdf.params.CompressionLevel
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.io.File

/** Dev check on the owner's own PDFs (the files/pdf folder): estimate versus real size per level. */
class RealPdfCompressTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun ownerPdfs() {
        val dir = File(ctx.getExternalFilesDir(null), "pdf")
        val engine = CompressEngine(ctx)
        for (f in dir.listFiles { x -> x.extension == "pdf" }.orEmpty().sortedBy { it.name }) {
            val t0 = System.currentTimeMillis()
            val a = runBlocking { engine.analyze(f, null) }
            Log.i("REALCMP", "${f.name} ${f.length() / 1024}KB images=${a.imageCount} imageKB=${a.imageBytes / 1024} mostlyText=${a.mostlyText} analyse=${System.currentTimeMillis() - t0}ms")
            for (lv in listOf(CompressionLevel.LIGHT, CompressionLevel.RECOMMENDED, CompressionLevel.STRONG)) {
                val out = File(ctx.cacheDir, "rc_${f.nameWithoutExtension}_${lv.name}.pdf")
                val t1 = System.currentTimeMillis()
                runBlocking { engine.process(CompressParams("t", f, out, lv)) { _, _ -> } }
                val pages = PDDocument.load(out).use { it.numberOfPages }
                Log.i("REALCMP", "  ${lv.name}: est=${a.estimatedSize.getValue(lv) / 1024}KB real=${out.length() / 1024}KB pages=$pages saved=${100 - out.length() * 100 / f.length()}% time=${System.currentTimeMillis() - t1}ms")
                out.delete()
            }
        }
    }

    @Test
    fun whatIsInsideBook() {
        val f = File(ctx.getExternalFilesDir(null), "pdf/book15.pdf")
        if (!f.exists()) return
        com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(ctx)
        PDDocument.load(f, com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly()).use { doc ->
            var plain = 0L; var withSmask = 0L; var stencil = 0L; var n = 0; var nS = 0; var nSt = 0
            var fonts = 0L; var other = 0L
            val seen = HashSet<Any>()
            for (page in doc.pages) {
                val res = page.resources ?: continue
                for (name in res.xObjectNames) {
                    val xo = res.getXObject(name)
                    if (xo is com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject && seen.add(xo.cosObject)) {
                        val len = xo.stream.length.toLong()
                        when {
                            xo.isStencil -> { stencil += len; nSt++ }
                            xo.softMask != null || xo.mask != null -> { withSmask += len; nS++ }
                            else -> { plain += len; n++ }
                        }
                    }
                }
                for (fn in res.fontNames) { val fd = res.getFont(fn)?.fontDescriptor; val ff = fd?.fontFile2 ?: fd?.fontFile3 ?: fd?.fontFile; if (ff != null && seen.add(ff.cosObject)) fonts += ff.length.toLong() }
            }
            Log.i("REALCMP", "BOOK plain=$n/${plain / 1024}KB smask=$nS/${withSmask / 1024}KB stencil=$nSt/${stencil / 1024}KB fonts=${fonts / 1024}KB pages=${doc.numberOfPages}")
        }
    }

    @Test
    fun contentStreamsInBook() {
        val f = File(ctx.getExternalFilesDir(null), "pdf/book15.pdf")
        if (!f.exists()) return
        com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(ctx)
        PDDocument.load(f, com.tom_roush.pdfbox.io.MemoryUsageSetting.setupTempFileOnly()).use { doc ->
            var enc = 0L; var dec = 0L; var uncompressed = 0; var n = 0
            for (page in doc.pages) {
                val c = page.cosObject.getDictionaryObject(com.tom_roush.pdfbox.cos.COSName.CONTENTS)
                val streams = when (c) { is com.tom_roush.pdfbox.cos.COSStream -> listOf(c); is com.tom_roush.pdfbox.cos.COSArray -> (0 until c.size()).mapNotNull { c.getObject(it) as? com.tom_roush.pdfbox.cos.COSStream }; else -> emptyList() }
                for (s in streams) { n++; enc += s.length; dec += s.createInputStream().use { it.readBytes().size }; if (s.getDictionaryObject(com.tom_roush.pdfbox.cos.COSName.FILTER) == null) uncompressed++ }
            }
            Log.i("REALCMP", "CONTENT streams=$n encoded=${enc / 1024}KB decoded=${dec / 1024}KB withoutFilter=$uncompressed")
        }
    }
}