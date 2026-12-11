package com.adeelit.pdf.core.pdf.docx

import kotlin.math.abs

/** One line of text read from a PDF page, with the details needed to guess headings, paragraphs and tables. */
data class TextLine(
    val text: String,
    val fontSize: Float,
    val bold: Boolean,
    /** Distance from the top of the page; grows downwards. */
    val y: Float,
    /** The line cut into cells where it has wide gaps; one cell means ordinary text. */
    val cells: List<String> = listOf(text),
    /** A block of text that is already a whole paragraph (read by text recognition); never joined with other lines. */
    val standalone: Boolean = false
)

/**
 * Turns the lines and pictures of a PDF page into Word blocks. A PDF has no real paragraphs or tables, so this guesses:
 * a line that continues a long, closely spaced line joins its paragraph; larger or bold single lines become headings;
 * neighbouring lines that split into several cells become a table.
 */
object ParagraphBuilder {

    /** The usual (median) font size of the body text across the whole document. */
    fun bodyFontSize(pages: List<List<TextLine>>): Float {
        val sizes = pages.flatMap { page -> page.map { it.fontSize } }.filter { it > 0f }.sorted()
        return if (sizes.isEmpty()) 11f else sizes[sizes.size / 2]
    }

    fun buildPage(
        lines: List<TextLine>,
        bodySize: Float,
        startsNewPage: Boolean,
        images: List<DocxImage> = emptyList()
    ): List<DocxBlock> {
        val sortedLines = lines.sortedBy { it.y }
        val blocks = ArrayList<DocxBlock>()
        var next = 0
        for (image in images.sortedBy { it.top }) {
            val before = ArrayList<TextLine>()
            while (next < sortedLines.size && sortedLines[next].y < image.top) before += sortedLines[next++]
            blocks += buildLines(before, bodySize)
            blocks += image
        }
        blocks += buildLines(sortedLines.subList(next, sortedLines.size), bodySize)

        if (startsNewPage && blocks.isNotEmpty()) {
            val first = blocks[0]
            if (first is DocxParagraph) {
                blocks[0] = first.copy(pageBreakBefore = true)
            } else {
                blocks.add(0, DocxParagraph(text = "", pageBreakBefore = true))
            }
        }
        return blocks
    }

    private fun buildLines(lines: List<TextLine>, bodySize: Float): List<DocxBlock> {
        if (lines.isEmpty()) return emptyList()
        val longestLine = lines.filter { !it.standalone }.maxOfOrNull { it.text.length }?.coerceAtLeast(1) ?: 1

        val out = ArrayList<DocxBlock>()
        var group = ArrayList<TextLine>()

        fun flush() {
            if (group.isNotEmpty()) {
                paragraphOf(group, bodySize)?.let { out += it }
                group = ArrayList()
            }
        }

        var i = 0
        while (i < lines.size) {
            val line = lines[i]

            if (isTabular(line)) {
                var j = i + 1
                while (j < lines.size && isTabular(lines[j]) &&
                    (lines[j].y - lines[j - 1].y) <= lines[j - 1].fontSize * 3f
                ) j++
                if (j - i >= 2) {
                    flush()
                    out += DocxTable(lines.subList(i, j).map { it.cells })
                    i = j
                    continue
                }
            }

            val previous = group.lastOrNull()
            val continues = previous != null && !line.standalone && !previous.standalone &&
                (line.y - previous.y) in 0f..(previous.fontSize * 1.5f) &&
                abs(line.fontSize - previous.fontSize) < 1.5f &&
                previous.text.length >= longestLine * 0.6f
            if (!continues) flush()
            group += line
            i++
        }
        flush()
        return out
    }

    private fun isTabular(line: TextLine) = !line.standalone && line.cells.size >= 2

    private fun paragraphOf(group: List<TextLine>, bodySize: Float): DocxParagraph? {
        val text = group.joinToString(" ") { it.text.trim() }.replace(Regex("\\s+"), " ").trim()
        if (text.isEmpty()) return null
        val size = group.map { it.fontSize }.average().toFloat()
        val allBold = group.all { it.bold }
        val isHeading = group.size <= 2 && text.length <= 120 &&
            (size >= bodySize * 1.2f || (allBold && size >= bodySize * 0.95f))
        return DocxParagraph(
            text = text,
            bold = isHeading || allBold,
            fontSizePt = if (isHeading && size > bodySize) size.coerceAtMost(28f) else null
        )
    }
}
