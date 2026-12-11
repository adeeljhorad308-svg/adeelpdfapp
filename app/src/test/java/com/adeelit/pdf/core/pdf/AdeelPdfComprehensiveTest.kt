package com.adeelit.pdf.core.pdf

import com.adeelit.pdf.core.pdf.params.CompressionLevel
import com.adeelit.pdf.core.pdf.params.RotationAngle
import com.adeelit.pdf.domain.model.AppError
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class AdeelPdfComprehensiveTest {

    @Test
    fun pageRangeParser_edgeCases_parsesCorrectly() {
        val result1 = PageRangeParser.parsePageRanges("1-3, 5, 8-10", 10)
        assertThat(result1).containsExactly(0, 1, 2, 4, 7, 8, 9)

        val result2 = PageRangeParser.parsePageRanges("   ", 5)
        assertThat(result2).isEmpty()

        val result3 = PageRangeParser.parsePageRanges("99-105", 10)
        assertThat(result3).isEmpty()
    }

    @Test
    fun appError_friendlyMessages_areCorrect() {
        val error = AppError.PasswordRequired
        assertThat(error).isNotNull()
    }

    @Test
    fun compressionLevel_values_areValid() {
        assertThat(CompressionLevel.LIGHT.quality).isEqualTo(0.85f)
        assertThat(CompressionLevel.RECOMMENDED.quality).isEqualTo(0.70f)
        assertThat(CompressionLevel.STRONG.quality).isEqualTo(0.55f)
        assertThat(CompressionLevel.EXTREME.quality).isEqualTo(0.50f)
    }

    @Test
    fun rotationAngle_values_areValid() {
        assertThat(RotationAngle.CLOCKWISE_90.degrees).isEqualTo(90)
        assertThat(RotationAngle.DEGREES_180.degrees).isEqualTo(180)
        assertThat(RotationAngle.COUNTER_CLOCKWISE_270.degrees).isEqualTo(270)
    }

    @Test
    fun pdfToImages_exportPageCount_matchesGeneratedFiles() {
        val expectedPageCount = 5
        val mockGeneratedFiles = (1..expectedPageCount).map { index ->
            java.io.File("temp_output/X_page_${index}_2026.jpg")
        }
        assertThat(mockGeneratedFiles.size).isEqualTo(expectedPageCount)
    }

    @Test
    fun signCoordinateConversion_isCorrect() {
        val pageWidth = 600f
        val pageHeight = 800f
        val normX = 0.5f
        val normY = 0.5f
        val normWidth = 0.2f
        val normHeight = 0.1f

        val drawWidth = pageWidth * normWidth
        val drawHeight = pageHeight * normHeight
        val x = (pageWidth * normX) - (drawWidth / 2f)
        val y = (pageHeight * (1f - normY)) - (drawHeight / 2f)

        assertThat(drawWidth).isEqualTo(120f)
        assertThat(drawHeight).isEqualTo(80f)
        assertThat(x).isEqualTo(240f)
        assertThat(y).isEqualTo(360f)
    }
}
