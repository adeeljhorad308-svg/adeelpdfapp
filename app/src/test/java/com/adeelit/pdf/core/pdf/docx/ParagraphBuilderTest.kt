package com.adeelit.pdf.core.pdf.docx

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File

class ParagraphBuilderTest {

    private fun line(text: String, y: Float, size: Float = 11f, bold: Boolean = false, cells: List<String> = listOf(text)) =
        TextLine(text, size, bold, y, cells)

    private val longText = "This is a long line of body text that wraps onto the next line of the same paragraph"

    private fun paragraphs(blocks: List<DocxBlock>) = blocks.filterIsInstance<DocxParagraph>()

    private fun mono(text: String, y: Float) = TextLine(
        text, 9f, false, y, runs = listOf(DocxRun(text, mono = true)), x = 50f, xEnd = 50f + text.length * 5f
    )

    @Test
    fun monospaceLines_becomeShadedCodeLines_thatAreNotJoined() {
        val result = paragraphs(ParagraphBuilder.buildPage(listOf(mono("val a = 1", 100f), mono("val b = 2", 110f)), 11f, false))
        assertThat(result).hasSize(2)
        assertThat(result.all { it.shaded && it.compact }).isTrue()
        assertThat(result[0].runs.single().mono).isTrue()
    }

    @Test
    fun listItems_stayOnTheirOwnLine() {
        val lines = listOf(line("1. First point of the list that is quite long indeed", 100f), line("2. Second point", 113f))
        val result = paragraphs(ParagraphBuilder.buildPage(lines, bodySize = 11f, startsNewPage = false))
        assertThat(result).hasSize(2)
    }

    @Test
    fun centredLine_isCentred_andIndentedLineKeepsItsIndent() {
        val body = TextLine("Body text on the left side of the page", 11f, false, 200f, x = 50f, xEnd = 300f)
        val title = TextLine("Centred title", 11f, false, 100f, x = 250f, xEnd = 362f)
        val indented = TextLine("Indented note", 11f, false, 300f, x = 90f, xEnd = 200f)
        val result = paragraphs(ParagraphBuilder.buildPage(listOf(body, title, indented), 11f, false, pageWidth = 612f))
        assertThat(result.first { it.text == "Centred title" }.align).isEqualTo("center")
        assertThat(result.first { it.text == "Indented note" }.indentLeftPt).isWithin(0.1f).of(40f)
        assertThat(result.first { it.text.startsWith("Body") }.align).isNull()
    }

    @Test
    fun runsOfALine_keepTheirLook() {
        val l = TextLine(
            "Plain bold", 11f, false, 100f,
            runs = listOf(DocxRun("Plain "), DocxRun("bold", bold = true, colorRgb = 0x1F4E9A)), x = 50f, xEnd = 120f
        )
        val p = paragraphs(ParagraphBuilder.buildPage(listOf(l), 11f, false)).single()
        assertThat(p.runs).hasSize(2)
        assertThat(p.runs[1].bold).isTrue()
        assertThat(p.runs[1].colorRgb).isEqualTo(0x1F4E9A)
    }

    @Test
    fun bodyFontSize_isTheMedian() {
        val pages = listOf(listOf(line("a", 0f, 11f), line("b", 14f, 11f), line("c", 28f, 24f)))
        assertThat(ParagraphBuilder.bodyFontSize(pages)).isEqualTo(11f)
        assertThat(ParagraphBuilder.bodyFontSize(emptyList())).isEqualTo(11f)
    }

    @Test
    fun wrappedLines_joinIntoOneParagraph() {
        val lines = listOf(line(longText, 100f), line("and the end of it.", 113f))
        val result = paragraphs(ParagraphBuilder.buildPage(lines, bodySize = 11f, startsNewPage = false))
        assertThat(result).hasSize(1)
        assertThat(result[0].text).endsWith("and the end of it.")
    }

    @Test
    fun shortLines_staySeparate() {
        val lines = listOf(line("Name: Ali", 100f), line("Age: 20", 113f), line(longText, 126f))
        val result = paragraphs(ParagraphBuilder.buildPage(lines, bodySize = 11f, startsNewPage = false))
        assertThat(result.map { it.text }).containsAtLeast("Name: Ali", "Age: 20").inOrder()
    }

    @Test
    fun bigLine_becomesBoldHeading() {
        val lines = listOf(line("Chapter One", 50f, size = 20f), line(longText, 90f))
        val result = paragraphs(ParagraphBuilder.buildPage(lines, bodySize = 11f, startsNewPage = false))
        assertThat(result[0].bold).isTrue()
        assertThat(result[0].fontSizePt).isEqualTo(20f)
        assertThat(result[1].bold).isFalse()
    }

    @Test
    fun largeGap_startsNewParagraph() {
        val lines = listOf(line(longText, 100f), line("Next paragraph starts here.", 160f))
        val result = paragraphs(ParagraphBuilder.buildPage(lines, bodySize = 11f, startsNewPage = false))
        assertThat(result).hasSize(2)
    }

    @Test
    fun newPage_marksFirstParagraphWithPageBreak() {
        val result = paragraphs(ParagraphBuilder.buildPage(listOf(line("Page two", 50f)), bodySize = 11f, startsNewPage = true))
        assertThat(result[0].pageBreakBefore).isTrue()
        val first = paragraphs(ParagraphBuilder.buildPage(listOf(line("Page one", 50f)), bodySize = 11f, startsNewPage = false))
        assertThat(first[0].pageBreakBefore).isFalse()
    }

    @Test
    fun consecutiveLinesWithCells_becomeATable() {
        val lines = listOf(
            line("Intro text", 50f),
            line("Name Age City", 100f, cells = listOf("Name", "Age", "City")),
            line("Ali 20 Lahore", 118f, cells = listOf("Ali", "20", "Lahore")),
            line("Sara 22 Multan", 136f, cells = listOf("Sara", "22", "Multan"))
        )
        val blocks = ParagraphBuilder.buildPage(lines, bodySize = 11f, startsNewPage = false)
        assertThat(blocks[0]).isInstanceOf(DocxParagraph::class.java)
        val table = blocks[1] as DocxTable
        assertThat(table.rows).hasSize(3)
        assertThat(table.rows[1]).containsExactly("Ali", "20", "Lahore").inOrder()
    }

    @Test
    fun singleLineWithCells_staysAParagraph() {
        val lines = listOf(line("Name   Ali", 100f, cells = listOf("Name", "Ali")))
        val blocks = ParagraphBuilder.buildPage(lines, bodySize = 11f, startsNewPage = false)
        assertThat(blocks).hasSize(1)
        assertThat(blocks[0]).isInstanceOf(DocxParagraph::class.java)
    }

    @Test
    fun tableRows_farApartAreNotOneTable() {
        val lines = listOf(
            line("A B", 100f, cells = listOf("A", "B")),
            line("C D", 300f, cells = listOf("C", "D"))
        )
        val blocks = ParagraphBuilder.buildPage(lines, bodySize = 11f, startsNewPage = false)
        assertThat(blocks.filterIsInstance<DocxTable>()).isEmpty()
    }

    @Test
    fun images_areInsertedBetweenLinesByPosition() {
        val image = DocxImage(File("x.jpeg"), 100f, 50f, top = 120f)
        val lines = listOf(line("Above", 50f), line("Below", 300f))
        val blocks = ParagraphBuilder.buildPage(lines, bodySize = 11f, startsNewPage = false, images = listOf(image))
        assertThat(blocks).hasSize(3)
        assertThat((blocks[0] as DocxParagraph).text).isEqualTo("Above")
        assertThat(blocks[1]).isEqualTo(image)
        assertThat((blocks[2] as DocxParagraph).text).isEqualTo("Below")
    }

    @Test
    fun newPage_startingWithImage_getsABreakParagraphFirst() {
        val image = DocxImage(File("x.jpeg"), 100f, 50f, top = 10f)
        val blocks = ParagraphBuilder.buildPage(listOf(line("Text", 200f)), bodySize = 11f, startsNewPage = true, images = listOf(image))
        val first = blocks[0] as DocxParagraph
        assertThat(first.pageBreakBefore).isTrue()
        assertThat(blocks[1]).isEqualTo(image)
    }

    @Test
    fun standaloneBlocks_neverJoin() {
        val lines = listOf(
            TextLine(longText, 11f, false, 100f, standalone = true),
            TextLine("Second block", 11f, false, 112f, standalone = true)
        )
        val result = paragraphs(ParagraphBuilder.buildPage(lines, bodySize = 11f, startsNewPage = false))
        assertThat(result).hasSize(2)
    }
}
