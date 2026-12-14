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
    val standalone: Boolean = false,
    /** The line cut into pieces that have their own look (bold, italic, colour, monospace). May be empty. */
    val runs: List<DocxRun> = emptyList(),
    /** Distance of the line start from the left page edge, and of its end (0 when unknown). */
    val x: Float = 0f,
    val xEnd: Float = 0f
) {
    /** True for code: every piece is written in a monospace font. */
    val isMono: Boolean get() = runs.isNotEmpty() && runs.all { it.mono }
}

/** A table found from its ruled lines, with its distance from the top of the page. */
data class PositionedTable(val top: Float, val table: DocxTable)

/**
 * Turns the lines and pictures of a PDF page into Word blocks. A PDF has no real paragraphs or tables, so this guesses:
 * a line that continues a long, closely spaced line joins its paragraph; larger or bold single lines become headings;
 * neighbouring lines that split into several cells become a table; monospace lines become shaded code lines;
 * list items stay on their own line; centred and indented lines keep their place.
 */
object ParagraphBuilder {

    private val LIST_ITEM = Regex("""^(•|●|▪|◦|[-–—*]|\d{1,3}[.)]|[A-Za-z][.)])\s+\S""")

    /** The usual (median) font size of the body text across the whole document. */
    fun bodyFontSize(pages: List<List<TextLine>>): Float {
        val sizes = pages.flatMap { page -> page.map { it.fontSize } }.filter { it > 0f }.sorted()
        return if (sizes.isEmpty()) 11f else sizes[sizes.size / 2]
    }

    fun buildPage(
        lines: List<TextLine>,
        bodySize: Float,
        startsNewPage: Boolean,
        images: List<DocxImage> = emptyList(),
        pageWidth: Float = 0f,
        tables: List<PositionedTable> = emptyList()
    ): List<DocxBlock> {
        val sortedLines = lines.sortedBy { it.y }
        val leftMargin = sortedLines
            .filter { !it.standalone && it.xEnd > it.x }
            .minOfOrNull { it.x } ?: 0f
        val layout = Layout(leftMargin, pageWidth)
        val blocks = ArrayList<DocxBlock>()
        var next = 0
        val extras: List<Pair<Float, DocxBlock>> =
            (images.map { it.top to (it as DocxBlock) } + tables.map { it.top to (it.table as DocxBlock) }).sortedBy { it.first }
        for ((top, block) in extras) {
            val before = ArrayList<TextLine>()
            while (next < sortedLines.size && sortedLines[next].y < top) before += sortedLines[next++]
            blocks += buildLines(before, bodySize, layout)
            blocks += block
        }
        blocks += buildLines(sortedLines.subList(next, sortedLines.size), bodySize, layout)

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

    private class Layout(val leftMargin: Float, val pageWidth: Float)

    private fun buildLines(lines: List<TextLine>, bodySize: Float, layout: Layout): List<DocxBlock> {
        if (lines.isEmpty()) return emptyList()
        val longestLine = lines.filter { !it.standalone }.maxOfOrNull { it.text.length }?.coerceAtLeast(1) ?: 1

        val out = ArrayList<DocxBlock>()
        var group = ArrayList<TextLine>()

        fun flush() {
            if (group.isNotEmpty()) {
                paragraphOf(group, bodySize, layout)?.let { out += it }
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
                !line.isMono && !previous.isMono &&
                !LIST_ITEM.containsMatchIn(line.text) &&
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

    private fun paragraphOf(group: List<TextLine>, bodySize: Float, layout: Layout): DocxParagraph? {
        val text = group.joinToString(" ") { it.text.trim() }.replace(Regex("\\s+"), " ").trim()
        if (text.isEmpty()) return null
        val first = group.first()
        val size = group.map { it.fontSize }.average().toFloat()
        val allBold = group.all { it.bold }
        val isCode = group.all { it.isMono }
        val isHeading = !isCode && group.size <= 2 && text.length <= 120 &&
            (size >= bodySize * 1.2f || (allBold && size >= bodySize * 0.95f))
        val isListItem = LIST_ITEM.containsMatchIn(first.text)

        var align: String? = null
        var indent = 0f
        if (!first.standalone && first.xEnd > first.x) {
            val width = first.xEnd - first.x
            val mid = (first.x + first.xEnd) / 2
            val offset = first.x - layout.leftMargin
            val centred = layout.pageWidth > 0f && group.size <= 3 && width < layout.pageWidth * 0.75f &&
                offset > 24f && abs(mid - layout.pageWidth / 2) <= layout.pageWidth * 0.03f
            if (centred) {
                align = "center"
            } else if (offset > 10f) {
                indent = offset.coerceAtMost(240f)
            }
        }

        return DocxParagraph(
            text = text,
            bold = isHeading || allBold,
            fontSizePt = when {
                isHeading && size > bodySize -> size.coerceAtMost(28f)
                abs(size - 11f) > 0.5f -> size.coerceIn(6f, 28f)
                else -> null
            },
            runs = if (isHeading || isCode || group.all { it.runs.isNotEmpty() }) {
                joinRuns(group, sizePt = null)
            } else {
                emptyList()
            },
            align = align,
            indentLeftPt = indent,
            shaded = isCode,
            compact = isCode || isListItem
        )
    }

    /** Joins the pieces of all lines of a paragraph, with one space between lines, merging neighbours that look the same. */
    private fun joinRuns(group: List<TextLine>, sizePt: Float?): List<DocxRun> {
        val merged = ArrayList<DocxRun>()
        for ((index, line) in group.withIndex()) {
            val pieces = line.runs.ifEmpty { listOf(DocxRun(line.text.trim())) }
            for ((pieceIndex, piece) in pieces.withIndex()) {
                var run = piece.copy(sizePt = sizePt ?: piece.sizePt)
                if (index > 0 && pieceIndex == 0) run = run.copy(text = " " + run.text.trimStart())
                val last = merged.lastOrNull()
                if (last != null && sameLook(last, run)) {
                    merged[merged.size - 1] = last.copy(text = last.text + run.text)
                } else {
                    merged += run
                }
            }
        }
        return merged.filter { it.text.isNotEmpty() }
    }

    private fun sameLook(a: DocxRun, b: DocxRun) =
        a.bold == b.bold && a.italic == b.italic && a.mono == b.mono && a.colorRgb == b.colorRgb && a.sizePt == b.sizePt
}
