package com.adeelit.pdf.core.pdf.docx

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FigureClustersTest {

    private fun curved(l: Float, t: Float, r: Float, b: Float) = PathBox(Box(l, t, r, b), figureLike = true)
    private fun plain(l: Float, t: Float, r: Float, b: Float) = PathBox(Box(l, t, r, b), figureLike = false)

    @Test
    fun threeCloseCurvedShapes_formOneFigure_andTakeInThePlainBoxAround() {
        val paths = listOf(
            plain(100f, 100f, 300f, 220f),
            curved(110f, 110f, 150f, 150f),
            curved(155f, 110f, 195f, 150f),
            curved(200f, 152f, 240f, 192f)
        )
        val figures = FigureClusters.find(paths, 612f, 792f)
        assertThat(figures).hasSize(1)
        assertThat(figures[0].left).isEqualTo(100f)
        assertThat(figures[0].bottom).isEqualTo(220f)
    }

    @Test
    fun tablesAndCodeBoxes_withStraightLinesOnly_areNotFigures() {
        val paths = List(20) { plain(50f, 100f + it * 12f, 500f, 101f + it * 12f) } + plain(50f, 100f, 500f, 340f)
        assertThat(FigureClusters.find(paths, 612f, 792f)).isEmpty()
    }

    @Test
    fun aSingleCurvedPath_isNotAFigure() {
        val paths = listOf(curved(10f, 10f, 60f, 60f))
        assertThat(FigureClusters.find(paths, 612f, 792f)).isEmpty()
    }

    @Test
    fun farApartShapes_makeSeparateFigures() {
        val paths = listOf(
            curved(50f, 50f, 90f, 90f), curved(95f, 50f, 135f, 90f), curved(140f, 50f, 180f, 90f),
            curved(50f, 400f, 90f, 440f), curved(95f, 400f, 135f, 440f), curved(140f, 400f, 180f, 440f)
        )
        assertThat(FigureClusters.find(paths, 612f, 792f)).hasSize(2)
    }

    @Test
    fun aRuledLineAcrossThePage_isNotPulledIntoTheFigure() {
        val paths = listOf(
            plain(36f, 110f, 576f, 110.5f),
            curved(100f, 100f, 140f, 140f), curved(145f, 100f, 185f, 140f), curved(190f, 100f, 230f, 140f)
        )
        val figures = FigureClusters.find(paths, 612f, 792f)
        assertThat(figures).hasSize(1)
        assertThat(figures[0].width).isLessThan(200f)
    }

    @Test
    fun boxShareInside_countsThinLinesByLength() {
        val zone = Box(0f, 0f, 100f, 100f)
        assertThat(Box(10f, 50f, 90f, 50.2f).shareInside(zone)).isGreaterThan(0.9f)
        assertThat(Box(10f, 150f, 90f, 150.2f).shareInside(zone)).isEqualTo(0f)
    }
}
