package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.adeelit.pdf.core.pdf.docx.Box
import com.adeelit.pdf.core.pdf.docx.DocxBlock
import com.adeelit.pdf.core.pdf.docx.DocxImage
import com.adeelit.pdf.core.pdf.docx.DocxParagraph
import com.adeelit.pdf.core.pdf.docx.DocxRun
import com.adeelit.pdf.core.pdf.docx.DocxTable
import com.adeelit.pdf.core.pdf.docx.DocxWriter
import com.adeelit.pdf.core.pdf.docx.FigureClusters
import com.adeelit.pdf.core.pdf.docx.Grid
import com.adeelit.pdf.core.pdf.docx.PositionedTable
import com.adeelit.pdf.core.pdf.docx.RuleBox
import com.adeelit.pdf.core.pdf.docx.TableGrid
import com.adeelit.pdf.core.pdf.docx.ParagraphBuilder
import com.adeelit.pdf.core.pdf.docx.PathBox
import com.adeelit.pdf.core.pdf.docx.TextLine
import com.adeelit.pdf.core.pdf.params.PdfToWordParams
import com.adeelit.pdf.domain.model.AppError
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.contentstream.PDFStreamEngine
import com.tom_roush.pdfbox.contentstream.operator.DrawObject
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingColor
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingColorN
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingColorSpace
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingDeviceCMYKColor
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingDeviceGrayColor
import com.tom_roush.pdfbox.contentstream.operator.color.SetNonStrokingDeviceRGBColor
import com.tom_roush.pdfbox.contentstream.operator.state.Concatenate
import com.tom_roush.pdfbox.contentstream.operator.state.Restore
import com.tom_roush.pdfbox.contentstream.operator.state.Save
import com.tom_roush.pdfbox.contentstream.operator.state.SetGraphicsStateParameters
import com.tom_roush.pdfbox.contentstream.operator.state.SetMatrix
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSNumber
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.StringWriter
import java.util.IdentityHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Converts a PDF to an editable Word (.docx) file on the device.
 * Text pages keep their text, headings, bold, italic, colours, monospace code, centred and indented lines, page breaks,
 * simple tables and pictures. Diagrams drawn with lines and shapes are saved as pictures so they are not lost.
 * Pages without a text layer (scans) are read with text recognition. Complex layouts (columns) are simplified.
 */
@Singleton
class PdfToWordEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : PdfEngine<PdfToWordParams> {

    init {
        PDFBoxResourceLoader.init(context)
    }

    /** Everything read from one PDF page before it is turned into Word blocks. */
    private class PageData(
        val lines: List<TextLine>,
        val images: List<RawImage>,
        /** Diagrams drawn with lines and shapes, in points from the top-left corner of the page. */
        val figures: List<Box>,
        /** Tables drawn with ruled lines, already filled with their text. */
        val tables: List<PositionedTable>,
        val widthPt: Float,
        val heightPt: Float,
        val topY: Float
    )

    /** A picture found on a page: where it sits (PDF coordinates, bottom-up) and how big it is in points. */
    private class RawImage(
        val xObject: PDImageXObject,
        val leftX: Float,
        val bottomY: Float,
        val widthPt: Float,
        val heightPt: Float
    )

    override suspend fun process(
        params: PdfToWordParams,
        onProgress: (percent: Int, message: String) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!params.inputFile.exists() || params.inputFile.length() == 0L) {
            throw AppError.CorruptedFile
        }

        val doc = try {
            if (!params.password.isNullOrEmpty()) {
                PDDocument.load(params.inputFile, params.password, MemoryUsageSetting.setupTempFileOnly())
            } else {
                PDDocument.load(params.inputFile, MemoryUsageSetting.setupTempFileOnly())
            }
        } catch (e: InvalidPasswordException) {
            if (params.password.isNullOrEmpty()) throw AppError.PasswordRequired else throw AppError.WrongPassword
        } catch (e: Exception) {
            Timber.e(e, "Error loading document for PDF to Word")
            throw AppError.CorruptedFile
        }

        val mediaDir = File(params.outputFile.parentFile, "media").apply { mkdirs() }
        var session: RecognizerSession? = null
        var sessionFailed = false
        var unprotectedCopy: File? = null

        // PdfRenderer cannot open password-protected files, so it reads a temporary unprotected copy (deleted with the job folder).
        fun renderSource(): File {
            if (params.password.isNullOrEmpty()) return params.inputFile
            unprotectedCopy?.let { return it }
            val copy = File(params.outputFile.parentFile, "render_copy.pdf")
            doc.isAllSecurityToBeRemoved = true
            doc.save(copy)
            unprotectedCopy = copy
            return copy
        }

        fun renderer(): RecognizerSession? {
            session?.let { return it }
            if (sessionFailed) return null
            return try {
                RecognizerSession(renderSource()).also { session = it }
            } catch (e: Exception) {
                Timber.w(e, "Could not open the page renderer")
                sessionFailed = true
                null
            }
        }

        try {
            val pageCount = doc.numberOfPages
            if (pageCount <= 0) throw AppError.CorruptedFile

            // 1. Read text, pictures and drawings of every page.
            val pages = ArrayList<PageData>(pageCount)
            for (i in 0 until pageCount) {
                if (!coroutineScope { isActive }) throw AppError.Cancelled
                pages += readPage(doc, i)
                onProgress(5 + ((i + 1) * 35) / pageCount, "Reading page ${i + 1} of $pageCount...")
            }

            // 2. Build the Word blocks page by page.
            val bodySize = ParagraphBuilder.bodyFontSize(pages.map { it.lines })
            val exporter = ImageExporter(mediaDir)
            val blocks = ArrayList<DocxBlock>()
            var figureCount = 0
            for (i in 0 until pageCount) {
                if (!coroutineScope { isActive }) throw AppError.Cancelled
                val page = pages[i]
                var lines = page.lines
                var keepImages = page.images
                var pageImageBlock: DocxImage? = null
                val images = ArrayList<DocxImage>()

                if (page.figures.isNotEmpty() && figureCount < MAX_FIGURES) {
                    onProgress(40 + ((i + 1) * 50) / pageCount, "Saving diagrams of page ${i + 1}...")
                    val saved = try {
                        renderer()?.renderRegions(i, page.figures.take(MAX_FIGURES - figureCount), mediaDir, figureCount + 1)
                    } catch (e: Exception) {
                        Timber.w(e, "Could not save a diagram")
                        null
                    } catch (e: OutOfMemoryError) {
                        Timber.w("Not enough memory for a diagram")
                        null
                    }
                    if (saved != null) {
                        images += saved
                        figureCount += saved.size
                    }
                }

                if (lines.isNotEmpty()) {
                    keepImages = keepImages.filterNot { isFullPage(it, page) }
                } else if (page.figures.isEmpty() && page.tables.isEmpty()) {
                    onProgress(40 + ((i + 1) * 50) / pageCount, "Reading scanned page ${i + 1} of $pageCount...")
                    val s = renderer()
                    val recognized = try {
                        s?.recognize(i) ?: emptyList()
                    } catch (e: Exception) {
                        Timber.w(e, "Text recognition failed for one page")
                        emptyList()
                    }
                    if (recognized.isNotEmpty()) {
                        lines = recognized.map {
                            TextLine(text = it.text, fontSize = bodySize, bold = false, y = it.topPt, standalone = true)
                        }
                        keepImages = keepImages.filterNot { isFullPage(it, page) }
                    } else if (keepImages.isEmpty() && s != null) {
                        // Nothing readable: keep the page as a picture so no content is lost.
                        val file = File(mediaDir, "page_$i.jpeg")
                        val size = s.renderPageJpeg(i, file)
                        if (size != null) {
                            pageImageBlock = DocxImage(file, size.first, size.second, top = 0f)
                        }
                    }
                }

                for (raw in keepImages) {
                    exporter.export(raw, page.topY)?.let { images += it }
                }
                pageImageBlock?.let { images += it }

                blocks += ParagraphBuilder.buildPage(
                    lines, bodySize, startsNewPage = i > 0, images = images, pageWidth = page.widthPt,
                    tables = page.tables
                )
            }

            val hasContent = blocks.any {
                (it is DocxParagraph && it.text.isNotBlank()) || it is DocxTable || it is DocxImage
            }
            if (!hasContent) {
                throw AppError.Unknown(Exception("No readable text found"))
            }

            onProgress(95, "Creating Word file...")
            DocxWriter.write(blocks, params.outputFile)
            onProgress(100, "Word file ready")
            params.outputFile
        } catch (e: AppError) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Error converting PDF to Word")
            throw AppError.Unknown(e)
        } finally {
            session?.close()
            unprotectedCopy?.delete()
            try {
                doc.close()
            } catch (e: Exception) {
                Timber.w(e, "Error closing document")
            }
        }
    }

    private fun isFullPage(image: RawImage, page: PageData): Boolean {
        val pageArea = page.widthPt * page.heightPt
        return pageArea > 0f && image.widthPt * image.heightPt > pageArea * 0.85f
    }

    private fun readPage(doc: PDDocument, pageIndex: Int): PageData {
        val page = doc.getPage(pageIndex)
        val box = page.cropBox ?: page.mediaBox

        var images: List<RawImage> = emptyList()
        var figures: List<Box> = emptyList()
        var grids: List<Grid> = emptyList()

        // First read of the text without leaving anything out: it tells where the words are.
        val firstRead = LineCollector(emptyList())
        firstRead.setSortByPosition(true)
        firstRead.setStartPage(pageIndex + 1)
        firstRead.setEndPage(pageIndex + 1)
        firstRead.writeText(doc, StringWriter())

        try {
            val finder = ShapeCollector()
            finder.processPage(page)
            images = finder.images.filter { it.widthPt >= 24f && it.heightPt >= 24f }
            if (page.rotation == 0) {
                figures = FigureClusters.find(
                    finder.paths.map { it.toTopDown(box.lowerLeftX, box.upperRightY) },
                    box.width,
                    box.height
                ).filter { fig ->
                    // Areas full of text (tables, code boxes, lists with chips) stay text; diagrams have little text.
                    val covered = firstRead.wordBoxes.sumOf { w ->
                        val iw = min(w.right, fig.right) - max(w.left, fig.left)
                        val ih = min(w.bottom, fig.bottom) - max(w.top, fig.top)
                        if (iw > 0f && ih > 0f) (iw * ih).toDouble() else 0.0
                    }
                    val share = if (fig.area > 0f) covered / fig.area else 1.0
                    Timber.d("Figure candidate %.0fx%.0f text share %.2f", fig.width, fig.height, share)
                    share <= MAX_TEXT_SHARE
                }
                // Tables drawn with ruled lines; a grid that is mostly inside a diagram belongs to the diagram.
                grids = TableGrid.find(finder.paths.map { it.toRule(box.lowerLeftX, box.upperRightY) })
                    .filterNot { g -> figures.any { TableGrid.mostlyInside(g, it) } }
            }
        } catch (e: Exception) {
            Timber.w(e, "Could not read pictures and drawings of a page")
        }
        // A picture that lies inside a diagram is part of that diagram.
        if (figures.isNotEmpty()) {
            images = images.filterNot { img ->
                val left = img.leftX - box.lowerLeftX
                val top = box.upperRightY - (img.bottomY + img.heightPt)
                val imgBox = Box(left, top, left + img.widthPt, top + img.heightPt)
                figures.any { imgBox.shareInside(it.expand(2f)) >= 0.5f }
            }
        }

        val built = grids.mapNotNull { grid -> tableFrom(grid, firstRead.wordItems)?.let { grid to it } }
        val tables = built.map { (grid, table) -> PositionedTable(grid.box.top, table) }
        val usedGrids = built.map { it.first }

        val collector = if (figures.isEmpty() && usedGrids.isEmpty()) {
            firstRead
        } else {
            LineCollector(figures.map { it.expand(2f) } + usedGrids.map { it.box.expand(1f) }).also {
                it.setSortByPosition(true)
                it.setStartPage(pageIndex + 1)
                it.setEndPage(pageIndex + 1)
                it.writeText(doc, StringWriter())
            }
        }

        return PageData(collector.lines, images, figures, tables, box.width, box.height, box.upperRightY)
    }

    /** Fills the cells of a ruled table with the words inside them; null when the grid holds hardly any text (decoration). */
    private fun tableFrom(grid: Grid, words: List<WordItem>): DocxTable? {
        val cells = Array(grid.rows) { Array(grid.columns) { ArrayList<WordItem>() } }
        var count = 0
        for (w in words) {
            val cx = (w.box.left + w.box.right) / 2
            val cy = w.baseline - (w.box.bottom - w.box.top) * 0.3f
            val (col, row) = grid.cellAt(cx, cy) ?: continue
            cells[row][col] += w
            count++
        }
        if (count < 2) return null
        val rows = cells.map { row ->
            row.map { cell ->
                val sorted = cell.sortedWith(compareBy({ Math.round(it.baseline / 3f) }, { it.box.left }))
                sorted.joinToString(" ") { it.text }
            }
        }
        val firstRow: List<WordItem> = cells[0].toList().flatten()
        val header = firstRow.size >= 2 && firstRow.count { it.bold } * 10 >= firstRow.size * 7
        val widths = List(grid.columns) { grid.xs[it + 1] - grid.xs[it] }
        return DocxTable(rows, widths, header)
    }

    /**
     * Collects the words of each line together with the details of their glyphs (bold, italic, monospace, colour),
     * splits lines into cells at wide gaps, and leaves out text inside diagrams and slanted watermarks.
     */
    private class LineCollector(private val excluded: List<Box>) : PDFTextStripper() {
        val lines = ArrayList<TextLine>()
        private val words = ArrayList<String>()
        private val starts = ArrayList<Float>()
        private val ends = ArrayList<Float>()
        private val looks = ArrayList<DocxRun>()
        private val positions = ArrayList<TextPosition>()

        /** Where every kept word sits (points from the page's top-left), used to tell diagrams from text-heavy areas. */
        val wordBoxes = ArrayList<Box>()
        val wordItems = ArrayList<WordItem>()

        init {
            // The text reader does not follow colour changes by itself.
            addOperator(SetNonStrokingColor())
            addOperator(SetNonStrokingColorN())
            addOperator(SetNonStrokingColorSpace())
            addOperator(SetNonStrokingDeviceCMYKColor())
            addOperator(SetNonStrokingDeviceGrayColor())
            addOperator(SetNonStrokingDeviceRGBColor())
        }

        private val colors = IdentityHashMap<TextPosition, Int>()
        private var lastColorObject: Any? = null
        private var lastColor = -1

        override fun processTextPosition(text: TextPosition) {
            try {
                val c = graphicsState.nonStrokingColor
                if (c !== lastColorObject) {
                    lastColorObject = c
                    lastColor = normalizeColor(c.toRGB() and 0xFFFFFF)
                }
                colors[text] = lastColor
            } catch (_: Exception) {
                colors[text] = -1
            }
            super.processTextPosition(text)
        }

        override fun writeString(text: String, textPositions: MutableList<TextPosition>) {
            val word = text.trim()
            if (word.isEmpty() || textPositions.isEmpty()) return
            val first = textPositions.first()
            if (isSlanted(first)) return
            val last = textPositions.last()
            val start = first.xDirAdj
            val end = last.xDirAdj + last.widthDirAdj
            val centreX = (start + end) / 2
            val centreY = first.yDirAdj - first.fontSizeInPt * 0.3f
            if (excluded.any { it.contains(centreX, centreY) }) return

            val fontHeight = first.fontSizeInPt
            val wordBox = Box(start, first.yDirAdj - fontHeight * 0.8f, end, first.yDirAdj + fontHeight * 0.2f)
            wordBoxes += wordBox
            val wordLook = lookOf(textPositions)
            wordItems += WordItem(word, wordBox, first.yDirAdj, wordLook.bold)
            words += word
            starts += start
            ends += end
            positions.addAll(textPositions)
            looks += lookOf(textPositions)
        }

        override fun writeLineSeparator() {
            flushLine()
        }

        override fun endPage(page: PDPage) {
            flushLine()
            colors.clear()
        }

        private fun lookOf(glyphs: List<TextPosition>): DocxRun {
            val names = glyphs.map { (it.font?.name ?: "").substringAfter('+').lowercase() }
            val half = glyphs.size / 2.0
            val bold = names.count { it.contains("bold") || it.contains("black") || it.contains("heavy") } > half
            val italic = names.count { it.contains("italic") || it.contains("oblique") } > half
            val mono = names.count { n -> MONO_HINTS.any { n.contains(it) } } > half
            val color = glyphs.groupingBy { colors[it] ?: -1 }.eachCount().maxByOrNull { it.value }?.key ?: -1
            return DocxRun(text = "", bold = bold, italic = italic, mono = mono, colorRgb = color)
        }

        private fun flushLine() {
            if (words.isEmpty() || positions.isEmpty()) {
                clear()
                return
            }
            val size = positions.map { it.fontSizeInPt }.average().toFloat()
            val boldCount = positions.count { (it.font?.name ?: "").contains("bold", ignoreCase = true) }

            val threshold = max(size * 1.3f, 9f)
            val cells = ArrayList<StringBuilder>()
            cells += StringBuilder(words[0])
            for (k in 1 until words.size) {
                if (starts[k] - ends[k - 1] > threshold) {
                    cells += StringBuilder(words[k])
                } else {
                    cells.last().append(' ').append(words[k])
                }
            }

            // Words that look the same become one piece of text.
            val runs = ArrayList<DocxRun>()
            for (k in words.indices) {
                val look = looks[k]
                val last = runs.lastOrNull()
                if (last != null && last.bold == look.bold && last.italic == look.italic &&
                    last.mono == look.mono && last.colorRgb == look.colorRgb
                ) {
                    runs[runs.size - 1] = last.copy(text = last.text + " " + words[k])
                } else {
                    if (last != null) runs[runs.size - 1] = last.copy(text = last.text + " ")
                    runs += look.copy(text = words[k])
                }
            }

            lines += TextLine(
                text = words.joinToString(" "),
                fontSize = size,
                bold = boldCount * 2 > positions.size,
                y = positions.first().yDirAdj,
                cells = cells.map { it.toString() },
                runs = runs,
                x = starts.first(),
                xEnd = ends.last()
            )
            clear()
        }

        private fun clear() {
            words.clear(); starts.clear(); ends.clear(); positions.clear(); looks.clear()
        }

        /** Text turned by an angle that is not a right angle, such as a "DRAFT" watermark. */
        private fun isSlanted(p: TextPosition): Boolean {
            val m = p.textMatrix ?: return false
            val a = abs(m.getValue(0, 0))
            val b = abs(m.getValue(0, 1))
            return a > 0.2f * (a + b) && b > 0.2f * (a + b)
        }

        private fun normalizeColor(rgb: Int): Int {
            val r = (rgb shr 16) and 0xFF
            val g = (rgb shr 8) and 0xFF
            val b = rgb and 0xFF
            val dark = r <= 0x40 && g <= 0x40 && b <= 0x40
            val light = r >= 0xF0 && g >= 0xF0 && b >= 0xF0
            // Black is Word's automatic colour; white text would vanish on Word's white page.
            return if (dark || light) -1 else rgb
        }

        companion object {
            private val MONO_HINTS = listOf("mono", "courier", "consolas", "menlo", "typewriter", "lucidaconsole", "code")
        }
    }

    /** One word and where it sits (points from the page's top-left). */
    private class WordItem(val text: String, val box: Box, val baseline: Float, val bold: Boolean)

    /** A drawn path in PDF coordinates (bottom-up). */
    private class RawPath(
        val minX: Float,
        val minY: Float,
        val maxX: Float,
        val maxY: Float,
        val figureLike: Boolean,
        val stroked: Boolean
    ) {
        fun toTopDown(originX: Float, topY: Float) =
            PathBox(Box(minX - originX, topY - maxY, maxX - originX, topY - minY), figureLike)

        fun toRule(originX: Float, topY: Float) =
            RuleBox(Box(minX - originX, topY - maxY, maxX - originX, topY - minY), stroked)
    }

    /** Finds the pictures and the drawn shapes of a page and where they are. */
    private class ShapeCollector : PDFStreamEngine() {
        val images = ArrayList<RawImage>()
        val paths = ArrayList<RawPath>()

        private var hasPoints = false
        private var minX = 0f
        private var minY = 0f
        private var maxX = 0f
        private var maxY = 0f
        private var curved = false
        private var slanted = false
        private var lastX = 0f
        private var lastY = 0f

        init {
            addOperator(Concatenate())
            addOperator(DrawObject())
            addOperator(SetGraphicsStateParameters())
            addOperator(Save())
            addOperator(Restore())
            addOperator(SetMatrix())
        }

        private fun num(operands: List<COSBase>, index: Int): Float = (operands[index] as COSNumber).floatValue()

        private fun reset() {
            hasPoints = false; curved = false; slanted = false
        }

        private fun extend(x: Float, y: Float) {
            if (!hasPoints) {
                minX = x; maxX = x; minY = y; maxY = y; hasPoints = true
            } else {
                minX = min(minX, x); maxX = max(maxX, x); minY = min(minY, y); maxY = max(maxY, y)
            }
        }

        private fun point(x: Float, y: Float) {
            val p = transformedPoint(x, y)
            extend(p.x, p.y)
            lastX = p.x
            lastY = p.y
        }

        private fun finishPath(stroked: Boolean) {
            if (hasPoints) {
                val w = maxX - minX
                val h = maxY - minY
                // Slanted lines and big curved shapes make a diagram. Small rounded chips (inline code, bullets) do not.
                val figureLike = (slanted && max(w, h) >= 8f) || (curved && h >= 18f && w >= 10f)
                paths += RawPath(minX, minY, maxX, maxY, figureLike, stroked)
            }
            reset()
        }

        override fun processOperator(operator: Operator, operands: MutableList<COSBase>) {
            try {
                when (operator.name) {
                    "m" -> point(num(operands, 0), num(operands, 1))
                    "l" -> {
                        val fromX = lastX
                        val fromY = lastY
                        point(num(operands, 0), num(operands, 1))
                        if (abs(lastX - fromX) > 1.5f && abs(lastY - fromY) > 1.5f) slanted = true
                    }
                    "c" -> {
                        point(num(operands, 0), num(operands, 1))
                        point(num(operands, 2), num(operands, 3))
                        point(num(operands, 4), num(operands, 5))
                        curved = true
                    }
                    "v", "y" -> {
                        point(num(operands, 0), num(operands, 1))
                        point(num(operands, 2), num(operands, 3))
                        curved = true
                    }
                    "re" -> {
                        val x = num(operands, 0)
                        val y = num(operands, 1)
                        val w = num(operands, 2)
                        val h = num(operands, 3)
                        point(x, y); point(x + w, y); point(x + w, y + h); point(x, y + h)
                    }
                    "S", "s", "B", "B*", "b", "b*" -> finishPath(stroked = true)
                    "f", "F", "f*" -> finishPath(stroked = false)
                    "n" -> reset()
                    "Do" -> drawObject(operator, operands)
                    else -> super.processOperator(operator, operands)
                }
            } catch (e: ClassCastException) {
                // An operand that is not a number: ignore this one operator.
            } catch (e: IndexOutOfBoundsException) {
                // Missing operand: ignore.
            }
        }

        private fun drawObject(operator: Operator, operands: MutableList<COSBase>) {
            if (operands.isEmpty()) return
            val name = operands[0] as? COSName ?: return
            val xObject = resources.getXObject(name)
            if (xObject is PDImageXObject) {
                val m = graphicsState.currentTransformationMatrix
                images += RawImage(
                    xObject = xObject,
                    leftX = m.translateX,
                    bottomY = m.translateY,
                    widthPt = abs(m.scalingFactorX),
                    heightPt = abs(m.scalingFactorY)
                )
            } else if (xObject is PDFormXObject) {
                showForm(xObject)
            }
        }
    }

    /** Saves pictures as JPEG files (shrunk to a sensible size) and keeps the total small. */
    private class ImageExporter(private val dir: File) {
        private var count = 0
        private var totalBytes = 0L

        fun export(raw: RawImage, pageTopY: Float): DocxImage? {
            if (count >= MAX_IMAGES || totalBytes >= MAX_TOTAL_BYTES) return null
            val file = File(dir, "img_${count + 1}.jpeg")
            var flat: Bitmap? = null
            try {
                val bitmap: Bitmap = raw.xObject.image ?: return null
                var source: Bitmap = bitmap
                val longest = max(bitmap.width, bitmap.height)
                if (longest > MAX_SIDE_PX || bitmap.hasAlpha()) {
                    val scale = if (longest > MAX_SIDE_PX) MAX_SIDE_PX.toFloat() / longest else 1f
                    val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
                    val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
                    val target = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    flat = target
                    val canvas = Canvas(target)
                    canvas.drawColor(Color.WHITE)
                    canvas.drawBitmap(bitmap, null, Rect(0, 0, w, h), null)
                    source = target
                }
                FileOutputStream(file).use { out -> source.compress(Bitmap.CompressFormat.JPEG, 80, out) }
            } catch (e: Exception) {
                Timber.w(e, "Could not save one picture")
                return null
            } catch (e: OutOfMemoryError) {
                Timber.w("Not enough memory for one picture")
                return null
            } finally {
                flat?.recycle()
            }
            if (file.length() == 0L) return null
            count++
            totalBytes += file.length()
            val top = pageTopY - (raw.bottomY + raw.heightPt)
            return DocxImage(file, raw.widthPt, raw.heightPt, top = top)
        }

        companion object {
            const val MAX_IMAGES = 300
            const val MAX_TOTAL_BYTES = 40L * 1024 * 1024
            const val MAX_SIDE_PX = 1600
        }
    }

    /** One block of text found on a scanned page and its distance from the page top in points. */
    private class RecognizedBlock(val text: String, val topPt: Float)

    /** Keeps one renderer and recognizer open while scanned pages and diagrams are read. */
    private class RecognizerSession(file: File) {
        private val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        private val renderer = PdfRenderer(pfd)
        private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
        private var recognizerUsed = false

        suspend fun recognize(pageIndex: Int): List<RecognizedBlock> {
            recognizerUsed = true
            val page = renderer.openPage(pageIndex)
            val pagePt = page.width
            val width = (page.width * 2).coerceAtLeast(1200)
            val height = (page.height * width.toFloat() / page.width).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            try {
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            } finally {
                page.close()
            }
            return try {
                val scale = width.toFloat() / pagePt.coerceAtLeast(1)
                val result = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
                result.textBlocks
                    .map { RecognizedBlock(it.text.replace(Regex("\\s+"), " ").trim(), (it.boundingBox?.top ?: 0) / scale) }
                    .filter { it.text.isNotEmpty() }
            } finally {
                bitmap.recycle()
            }
        }

        /** Saves the given areas of a page (diagrams) as sharp JPEG pictures. Areas are in points from the page's top-left. */
        fun renderRegions(pageIndex: Int, regions: List<Box>, dir: File, firstNumber: Int): List<DocxImage> {
            val page = renderer.openPage(pageIndex)
            val widthPt = page.width.toFloat()
            val heightPt = page.height.toFloat()
            val scale = min(3f, 1800f / widthPt)
            val bitmap = Bitmap.createBitmap(
                (widthPt * scale).toInt().coerceAtLeast(1),
                (heightPt * scale).toInt().coerceAtLeast(1),
                Bitmap.Config.ARGB_8888
            )
            val saved = ArrayList<DocxImage>()
            try {
                bitmap.eraseColor(Color.WHITE)
                try {
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                } finally {
                    page.close()
                }
                for ((index, region) in regions.withIndex()) {
                    val left = (region.left - 2f).coerceAtLeast(0f)
                    val top = (region.top - 2f).coerceAtLeast(0f)
                    val right = (region.right + 2f).coerceAtMost(widthPt)
                    val bottom = (region.bottom + 2f).coerceAtMost(heightPt)
                    val x = (left * scale).toInt().coerceIn(0, bitmap.width - 1)
                    val y = (top * scale).toInt().coerceIn(0, bitmap.height - 1)
                    val w = ((right - left) * scale).toInt().coerceAtMost(bitmap.width - x)
                    val h = ((bottom - top) * scale).toInt().coerceAtMost(bitmap.height - y)
                    if (w < 8 || h < 8) continue
                    val crop = Bitmap.createBitmap(bitmap, x, y, w, h)
                    val file = File(dir, "figure_${firstNumber + index}.jpeg")
                    try {
                        FileOutputStream(file).use { crop.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                    } finally {
                        crop.recycle()
                    }
                    if (file.length() > 0L) saved += DocxImage(file, right - left, bottom - top, top = top)
                }
            } finally {
                bitmap.recycle()
            }
            return saved
        }

        /** Renders a whole page to a JPEG; returns its size in points (scaled to fit a Word page), or null on failure. */
        fun renderPageJpeg(pageIndex: Int, target: File): Pair<Float, Float>? {
            val page = renderer.openPage(pageIndex)
            val widthPt = page.width.toFloat()
            val heightPt = page.height.toFloat()
            val width = 1100
            val height = (heightPt * width / widthPt).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            return try {
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                FileOutputStream(target).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 80, it) }
                val outWidth = DocxWriter.CONTENT_WIDTH_PT
                Pair(outWidth, outWidth * heightPt / widthPt)
            } catch (e: Exception) {
                null
            } finally {
                page.close()
                bitmap.recycle()
            }
        }

        fun close() {
            if (recognizerUsed) try { recognizer.close() } catch (_: Exception) {}
            try { renderer.close() } catch (_: Exception) {}
            try { pfd.close() } catch (_: Exception) {}
        }
    }

    private companion object {
        const val MAX_FIGURES = 40
        const val MAX_TEXT_SHARE = 0.30
    }
}
