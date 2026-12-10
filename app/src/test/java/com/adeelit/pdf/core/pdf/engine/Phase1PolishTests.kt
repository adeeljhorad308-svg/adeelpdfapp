package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.adeelit.pdf.core.files.FileNameGenerator
import com.adeelit.pdf.core.pdf.params.SignParams
import com.adeelit.pdf.domain.model.ToolType
import com.google.common.truth.Truth.assertThat
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class Phase1PolishTests {

    @get:Rule
    @JvmField
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context

    @Before
    fun setup() {
        tempFolder.create()
        context = ApplicationProvider.getApplicationContext()
    }

    private fun createSamplePdf(pageCount: Int = 2): File {
        val file = tempFolder.newFile("sample_input.pdf")
        val doc = PDDocument()
        for (i in 0 until pageCount) {
            doc.addPage(PDPage())
        }
        doc.save(file)
        doc.close()
        return file
    }

    @Test
    fun signEngine_cropsSignatureAndHandlesRepeatModes() = runBlocking {
        val inputFile = createSamplePdf(pageCount = 3)
        val outputFile = tempFolder.newFile("signed_repeat.pdf")

        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        for (y in 40..60) {
            for (x in 30..70) {
                bitmap.setPixel(x, y, android.graphics.Color.BLACK)
            }
        }

        val engine = SignEngine(context)
        val cropped = engine.cropSignature(bitmap, paddingPx = 4)
        assertThat(cropped.width).isLessThan(100)
        assertThat(cropped.height).isLessThan(100)

        val params = SignParams(
            inputFile = inputFile,
            outputFile = outputFile,
            signatureBitmap = bitmap,
            repeatMode = "ALL"
        )

        val result = engine.process(params) { _, _ -> }
        assertThat(result.exists()).isTrue()
        val doc = PDDocument.load(result)
        assertThat(doc.numberOfPages).isEqualTo(3)
        doc.close()
    }

    @Test
    fun signEngine_cropSignature_quadrantZigZag() {
        val bitmap = Bitmap.createBitmap(1200, 1200, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.TRANSPARENT)
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
            strokeWidth = 10f
            style = android.graphics.Paint.Style.STROKE
        }
        canvas.drawLine(120f, 1100f, 900f, 700f, paint)
        canvas.drawLine(150f, 150f, 850f, 850f, paint)

        val engine = SignEngine(context)
        val cropped = engine.cropSignature(bitmap, paddingPx = 8)

        assertThat(cropped.width).isGreaterThan(700)
        assertThat(cropped.height).isGreaterThan(350)
    }

    @Test
    fun fileNameGenerator_extensionsAreCorrect() {
        val ocrName = FileNameGenerator.generateName("report.pdf", ToolType.OCR)
        assertThat(ocrName).endsWith(".txt")

        val imgName = FileNameGenerator.generateName("report.pdf", ToolType.PDF_TO_IMAGES, pageNumber = 1)
        assertThat(imgName).contains("page_1")
        assertThat(imgName).endsWith(".jpg")

        val pdfName = FileNameGenerator.generateName("report.pdf", ToolType.ROTATE)
        assertThat(pdfName).endsWith(".pdf")
    }
}
