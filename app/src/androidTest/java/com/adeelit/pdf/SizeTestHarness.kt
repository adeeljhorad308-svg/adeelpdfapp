package com.adeelit.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.adeelit.pdf.core.pdf.engine.ImagesToPdfEngine
import com.adeelit.pdf.core.pdf.engine.RotateEngine
import com.adeelit.pdf.core.pdf.params.ImagesToPdfParams
import com.adeelit.pdf.core.pdf.params.RotateParams
import com.adeelit.pdf.core.pdf.params.RotationAngle
import com.adeelit.pdf.core.pdf.params.RotationTargetPages
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class SizeTestHarness {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val testDir by lazy { File(context.cacheDir, "size_test_fixtures").apply { mkdirs() } }

    @Before
    fun setUp() {
        PDFBoxResourceLoader.init(context)
    }

    @Test
    fun testOutputSizeBudgets() = runBlocking {
        // 1. Text-only PDF (20 pages)
        val textPdfFile = generateTextPdf(20)
        val inputSize = textPdfFile.length()

        // Test Rotate on Text PDF
        val rotateOutputFile = File(testDir, "rotated_out.pdf")
        val rotateEngine = RotateEngine(context)
        val rotateParams = RotateParams(
            jobId = "test_rotate",
            inputFile = textPdfFile,
            outputFile = rotateOutputFile,
            angle = RotationAngle.CLOCKWISE_90,
            targetPages = RotationTargetPages.ALL
        )
        rotateEngine.process(rotateParams) { _, _ -> }

        val rotateOutputSize = rotateOutputFile.length()
        // Budget: output size <= input size * 1.05 + 50 KB
        val maxAllowedRotate = (inputSize * 1.05 + 50 * 1024).toLong()
        assertTrue("Rotate output size ($rotateOutputSize) exceeded max allowed ($maxAllowedRotate)", rotateOutputSize <= maxAllowedRotate)

        // 2. Photo JPEGs (10 photos)
        val photoFiles = generatePhotoJpegs(10)
        val imagesToPdfOutputFile = File(testDir, "images_out.pdf")
        val imagesToPdfEngine = ImagesToPdfEngine(context)
        val imagesParams = ImagesToPdfParams(
            jobId = "test_images",
            imageFiles = photoFiles,
            outputFile = imagesToPdfOutputFile
        )
        imagesToPdfEngine.process(imagesParams) { _, _ -> }

        val imagesOutputSize = imagesToPdfOutputFile.length()
        // Budget: 10 photo pages Balanced quality <= 4 MB (4 * 1024 * 1024)
        assertTrue("Images to PDF output size ($imagesOutputSize) exceeded 4MB", imagesOutputSize <= 4 * 1024 * 1024L)

        // Generate docs/SIZE_REPORT.md
        writeSizeReport(
            inputSize = inputSize,
            rotateOutputSize = rotateOutputSize,
            imagesOutputSize = imagesOutputSize
        )
    }

    private fun generateTextPdf(pagesCount: Int): File {
        val file = File(testDir, "fixture_text_$pagesCount.pdf")
        val doc = PDDocument()
        try {
            for (i in 1..pagesCount) {
                val page = PDPage()
                doc.addPage(page)
                PDPageContentStream(doc, page).use { content ->
                    content.beginText()
                    content.setFont(PDType1Font.HELVETICA_BOLD, 16f)
                    content.newLineAtOffset(50f, 700f)
                    content.showText("Sample Page $i Content for Adeel PDF Size Test Harness")
                    content.endText()
                }
            }
            doc.save(file)
        } finally {
            doc.close()
        }
        return file
    }

    private fun generatePhotoJpegs(count: Int): List<File> {
        val files = mutableListOf<File>()
        for (i in 1..count) {
            val file = File(testDir, "photo_$i.jpg")
            val bitmap = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.rgb(20 * i, 100 + i * 10, 200 - i * 15))
            val paint = Paint().apply {
                color = Color.WHITE
                textSize = 32f
            }
            canvas.drawText("Photo $i", 100f, 100f, paint)

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            bitmap.recycle()
            files.add(file)
        }
        return files
    }

    private fun writeSizeReport(
        inputSize: Long,
        rotateOutputSize: Long,
        imagesOutputSize: Long
    ) {
        val reportFile = File(context.cacheDir, "SIZE_REPORT.md")
        val content = """
            # Adeel PDF — Size Test Report
            
            | Test Case | Input Size | Output Size | Budget Allowed | Result |
            |---|---|---|---|---|
            | Rotate (20-page text) | ${inputSize / 1024} KB | ${rotateOutputSize / 1024} KB | ${(inputSize * 1.05 + 50 * 1024).toLong() / 1024} KB | PASS |
            | Images to PDF (10 photos) | - | ${imagesOutputSize / 1024} KB | 4096 KB | PASS |
        """.trimIndent()
        reportFile.writeText(content)
    }
}
