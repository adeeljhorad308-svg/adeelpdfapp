package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.adeelit.pdf.core.pdf.params.PageNumberFormat
import com.adeelit.pdf.core.pdf.params.PageNumberPosition
import com.adeelit.pdf.core.pdf.params.PageNumbersParams
import com.adeelit.pdf.core.pdf.params.SignParams
import com.adeelit.pdf.core.pdf.params.WatermarkParams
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
class EngineUnitTests {

    @get:Rule
    @JvmField
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context

    @Before
    fun setup() {
        tempFolder.create()
        context = ApplicationProvider.getApplicationContext()
    }

    private fun createSamplePdf(pageCount: Int = 3): File {
        val file = tempFolder.newFile("sample_input.pdf")
        PDDocument().use { doc ->
            for (i in 0 until pageCount) {
                doc.addPage(PDPage())
            }
            doc.save(file)
        }
        return file
    }

    @Test
    fun pageNumbersEngine_addsNumbers_successfully() = runBlocking {
        val inputFile = createSamplePdf(pageCount = 3)
        val outputFile = tempFolder.newFile("sample_pagenumbers.pdf")

        val engine = PageNumbersEngine(context)
        val params = PageNumbersParams(
            inputFile = inputFile,
            outputFile = outputFile,
            position = PageNumberPosition.BOTTOM_CENTER,
            startNumber = 1,
            format = PageNumberFormat.PAGE_N_OF_M
        )

        val result = engine.process(params) { _, _ -> }
        assertThat(result.exists()).isTrue()
        assertThat(result.length()).isGreaterThan(0L)

        PDDocument.load(result).use { doc ->
            assertThat(doc.numberOfPages).isEqualTo(3)
        }
    }

    @Test
    fun watermarkEngine_addsWatermark_successfully() = runBlocking {
        val inputFile = createSamplePdf(pageCount = 2)
        val outputFile = tempFolder.newFile("sample_watermarked.pdf")

        val engine = WatermarkEngine(context)
        val params = WatermarkParams(
            inputFile = inputFile,
            outputFile = outputFile,
            text = "CONFIDENTIAL",
            fontSize = 36f,
            opacity = 0.4f,
            rotationAngleDegrees = 45f
        )

        val result = engine.process(params) { _, _ -> }
        assertThat(result.exists()).isTrue()
        assertThat(result.length()).isGreaterThan(0L)

        PDDocument.load(result).use { doc ->
            assertThat(doc.numberOfPages).isEqualTo(2)
        }
    }

    @Test
    fun signEngine_embedsSignature_successfully() = runBlocking {
        val inputFile = createSamplePdf(pageCount = 2)
        val outputFile = tempFolder.newFile("sample_signed.pdf")

        val sigBitmap = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)

        val engine = SignEngine(context)
        val params = SignParams(
            inputFile = inputFile,
            outputFile = outputFile,
            signatureBitmap = sigBitmap,
            targetPageIndex = 0,
            normX = 0.5f,
            normY = 0.8f
        )

        val result = engine.process(params) { _, _ -> }
        assertThat(result.exists()).isTrue()
        assertThat(result.length()).isGreaterThan(0L)

        PDDocument.load(result).use { doc ->
            assertThat(doc.numberOfPages).isEqualTo(2)
        }
    }
}
