package com.adeelit.pdf.core.pdf.docx

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TableGridTest {

    private fun hLine(x1: Float, x2: Float, y: Float) = RuleBox(Box(x1, y, x2, y + 0.5f), stroked = false)
    private fun vLine(x: Float, y1: Float, y2: Float) = RuleBox(Box(x, y1, x + 0.5f, y2), stroked = false)

    @Test
    fun ruledTable_givesItsColumnsAndRows() {
        val lines = listOf(
            hLine(50f, 350f, 100f), hLine(50f, 350f, 140f), hLine(50f, 350f, 200f),
            vLine(50f, 100f, 200f), vLine(150f, 100f, 200f), vLine(350f, 100f, 200f)
        )
        val grids = TableGrid.find(lines)
        assertThat(grids).hasSize(1)
        assertThat(grids[0].columns).isEqualTo(2)
        assertThat(grids[0].rows).isEqualTo(2)
        assertThat(grids[0].cellAt(100f, 120f)).isEqualTo(0 to 0)
        assertThat(grids[0].cellAt(200f, 170f)).isEqualTo(1 to 1)
        assertThat(grids[0].cellAt(10f, 10f)).isNull()
    }

    @Test
    fun strokedCellOutlines_formATable() {
        val cells = listOf(
            RuleBox(Box(50f, 100f, 150f, 140f), true), RuleBox(Box(150f, 100f, 350f, 140f), true),
            RuleBox(Box(50f, 140f, 150f, 200f), true), RuleBox(Box(150f, 140f, 350f, 200f), true)
        )
        val grids = TableGrid.find(cells)
        assertThat(grids).hasSize(1)
        assertThat(grids[0].columns).isEqualTo(2)
        assertThat(grids[0].rows).isEqualTo(2)
    }

    @Test
    fun aSingleBox_orLooseRules_areNotATable() {
        assertThat(TableGrid.find(listOf(RuleBox(Box(50f, 100f, 350f, 200f), true)))).isEmpty()
        assertThat(TableGrid.find(listOf(hLine(50f, 350f, 100f), hLine(50f, 350f, 300f)))).isEmpty()
    }
}