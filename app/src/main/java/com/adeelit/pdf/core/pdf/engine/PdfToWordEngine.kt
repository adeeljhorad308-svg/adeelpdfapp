package com.adeelit.pdf.core.pdf.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.adeelit.pdf.core.pdf.docx.DocxBlock
import com.adeelit.pdf.core.pdf.docx.DocxImage
import com.adeelit.pdf.core.pdf.docx.DocxParagraph
import com.adeelit.pdf.core.pdf.docx.DocxTable
import com.adeelit.pdf.core.pdf.docx.DocxWriter
import com.adeelit.pdf.core.pdf.docx.ParagraphBuilder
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
import com.tom_roush.pdfbox.contentstream.operator.state.Concatenate
import com.tom_roush.pdfbox.contentstream.operator.state.Restore
import com.tom_roush.pdfbox.contentstream.operator.state.Save
import com.tom_roush.pdfbox.contentstream.operator.state.SetGraphicsStateParameters
import com.tom_roush.pdfbox.contentstream.operator.state.SetMatrix
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSName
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
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max

/**
 * Converts a PDF to an editable Word (.docx) file on the device.
 * Text pages keep their text, headings, bold, page breaks, simple tables and pictures. Pages without a text layer
 * (scans) are read with text recognition. Complex layouts (columns, drawings) are simplified.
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
        val widthPt: Float,
        val heightPt: Float,
        val topY: Float
    )

    /** A picture found on a page: where it sits (PDF coordinates, bottom-up) and how big it is in points. */
    private class RawImage(val xObject: PDImageXObject, val bottomY: Float, val widthPt: Float, val heightPt: Float)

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
        try {
            val pageCount = doc.numberOfPages
            if (pageCount <= 0) throw AppError.CorruptedFile

            // 1. Read text and pictures of every page.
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
            for (i in 0 until pageCount) {
                if (!coroutineScope { isActive }) throw AppError.Cancelled
                val page = pages[i]
                var lines = page.lines
                var keepImages = page.images
                var pageImageBlock: DocxImage? = null

                if (lines.isNotEmpty()) {
                    keepImages = keepImages.filterNot { isFullPage(it, page) }
                } else {
                    onProgress(40 + ((i + 1) * 50) / pageCount, "Reading scanned page ${i + 1} of $pageCount...")
                    val s = session ?: RecognizerSession(params.inputFile).also { session = it }
                    val recognized = try {
                        s.recognize(i)
                    } catch (e: Exception) {
                        Timber.w(e, "Text recognition failed for one page")
                        emptyList()
                    }
                    if (recognized.isNotEmpty()) {
                        lines = recognized.map {
                            TextLine(text = it.text, fontSize = bodySize, bold = false, y = it.topPt, standalone = true)
                        }
                        keepImages = keepImages.filterNot { isFullPage(it, page) }
                    } else if (keepImages.isEmpty()) {
                        // Nothing readable: keep the page as a picture so no content is lost.
                        val file = File(mediaDir, "page_$i.jpeg")
                        val size = s.renderPageJpeg(i, file)
                        if (size != null) {
                            pageImageBlock = DocxImage(file, size.first, size.second, top = 0f)
                        }
                    }
                }

                val images = ArrayList<DocxImage>()
                for (raw in keepImages) {
                    exporter.export(raw, page.topY)?.let { images += it }
                }
                pageImageBlock?.let { images += it }

                blocks += ParagraphBuilder.buildPage(lines, bodySize, startsNewPage = i > 0, images = images)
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

        val collector = LineCollector()
        collector.setSortByPosition(true)
        collector.setStartPage(pageIndex + 1)
        collector.setEndPage(pageIndex + 1)
        collector.writeText(doc, StringWriter())

        val images = try {
            val finder = ImageCollector()
            finder.processPage(page)
            finder.found.filter { it.widthPt >= 24f && it.heightPt >= 24f }
        } catch (e: Exception) {
            Timber.w(e, "Could not read pictures of a page")
            emptyList()
        }

        return PageData(collector.lines, images, box.width, box.height, box.upperRightY)
    }

    /** Collects the words of each line together with the details of their glyphs and splits lines into cells at wide gaps. */
    private class LineCollector : PDFTextStripper() {
        val lines = ArrayList<TextLine>()
        private val words = ArrayList<String>()
        private val starts = ArrayList<Float>()
        private val ends = ArrayList<Float>()
        private val positions = ArrayList<TextPosition>()

        override fun writeString(text: String, textPositions: MutableList<TextPosition>) {
            val word = text.trim()
            if (word.isEmpty() || textPositions.isEmpty()) return
            words += word
            starts += textPositions.first().xDirAdj
            val last = textPositions.last()
            ends += last.xDirAdj + last.widthDirAdj
            positions.addAll(textPositions)
        }

        override fun writeLineSeparator() {
            flushLine()
        }

        override fun endPage(page: PDPage) {
            flushLine()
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

            lines += TextLine(
                text = words.joinToString(" "),
                fontSize = size,
                bold = boldCount * 2 > positions.size,
                y = positions.first().yDirAdj,
                cells = cells.map { it.toString() }
            )
            clear()
        }

        private fun clear() {
            words.clear(); starts.clear(); ends.clear(); positions.clear()
        }
    }

    /** Finds the pictures drawn on a page and where they are. */
    private class ImageCollector : PDFStreamEngine() {
        val found = ArrayList<RawImage>()

        init {
            addOperator(Concatenate())
            addOperator(DrawObject())
            addOperator(SetGraphicsStateParameters())
            addOperator(Save())
            addOperator(Restore())
            addOperator(SetMatrix())
        }

        override fun processOperator(operator: Operator, operands: MutableList<COSBase>) {
            if (operator.name == "Do" && operands.isNotEmpty()) {
                val name = operands[0] as? COSName ?: return
                val xObject = resources.getXObject(name)
                if (xObject is PDImageXObject) {
                    val m = graphicsState.currentTransformationMatrix
                    found += RawImage(
                        xObject = xObject,
                        bottomY = m.translateY,
                        widthPt = abs(m.scalingFactorX),
                        heightPt = abs(m.scalingFactorY)
                    )
                } else if (xObject is PDFormXObject) {
                    showForm(xObject)
                }
            } else {
                super.processOperator(operator, operands)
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

    /** Keeps one renderer and recognizer open while scanned pages are read. */
    private class RecognizerSession(file: File) {
        private val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        private val renderer = PdfRenderer(pfd)
        private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        suspend fun recognize(pageIndex: Int): List<RecognizedBlock> {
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
            try { recognizer.close() } catch (_: Exception) {}
            try { renderer.close() } catch (_: Exception) {}
            try { pfd.close() } catch (_: Exception) {}
        }
    }
}
