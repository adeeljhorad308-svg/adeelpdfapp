package com.adeelit.pdf.core.pdf.docx

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** A piece of the Word document: a paragraph, a table or a picture. */
sealed interface DocxBlock

/** One paragraph of the Word document. */
data class DocxParagraph(
    val text: String,
    val bold: Boolean = false,
    /** Font size in points; null keeps the document default (11 pt). */
    val fontSizePt: Float? = null,
    /** Starts this paragraph on a new page (used for the first paragraph of every PDF page after the first). */
    val pageBreakBefore: Boolean = false
) : DocxBlock

/** A table; every row has the same number of cells. */
data class DocxTable(val rows: List<List<String>>) : DocxBlock

/** A JPEG picture stored in [file], shown [widthPt] x [heightPt] points big. [top] is its distance from the top of its PDF page. */
data class DocxImage(
    val file: File,
    val widthPt: Float,
    val heightPt: Float,
    val top: Float = 0f
) : DocxBlock

/**
 * Writes a minimal but valid .docx file (a zip of a few XML parts) without any extra library.
 * Text, bold, font size, page breaks, simple tables and JPEG pictures are written.
 */
object DocxWriter {

    private const val W_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
    private const val R_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val WP_NS = "http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"
    private const val A_NS = "http://schemas.openxmlformats.org/drawingml/2006/main"
    private const val PIC_NS = "http://schemas.openxmlformats.org/drawingml/2006/picture"

    /** Usable page width between the margins (A4, 2 cm margins) in points and in twips. */
    const val CONTENT_WIDTH_PT = 481.9f
    private const val CONTENT_WIDTH_TWIPS = 9638
    private const val MAX_IMAGE_HEIGHT_PT = 650f
    private const val EMU_PER_PT = 12700L

    fun write(blocks: List<DocxBlock>, output: File) {
        val usable = blocks.filter { it !is DocxImage || it.file.exists() }
        val images = usable.filterIsInstance<DocxImage>()
        output.parentFile?.mkdirs()
        ZipOutputStream(FileOutputStream(output).buffered()).use { zip ->
            zip.putText("[Content_Types].xml", CONTENT_TYPES)
            zip.putText("_rels/.rels", ROOT_RELS)
            zip.putText("word/_rels/document.xml.rels", documentRels(images.size))
            zip.putText("word/styles.xml", STYLES)
            zip.putText("word/document.xml", documentXml(usable))
            images.forEachIndexed { index, image ->
                zip.putNextEntry(ZipEntry("word/media/image${index + 1}.jpeg"))
                FileInputStream(image.file).use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    fun documentXml(blocks: List<DocxBlock>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<w:document xmlns:w="$W_NS" xmlns:r="$R_NS" xmlns:wp="$WP_NS" xmlns:a="$A_NS" xmlns:pic="$PIC_NS"><w:body>""")
        var imageNumber = 0
        for (block in blocks) {
            when (block) {
                is DocxParagraph -> appendParagraph(sb, block)
                is DocxTable -> appendTable(sb, block)
                is DocxImage -> {
                    imageNumber++
                    appendImage(sb, block, imageNumber)
                }
            }
        }
        sb.append(
            """<w:sectPr><w:pgSz w:w="11906" w:h="16838"/>""" +
                """<w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134" w:header="708" w:footer="708" w:gutter="0"/></w:sectPr>"""
        )
        sb.append("</w:body></w:document>")
        return sb.toString()
    }

    private fun appendParagraph(sb: StringBuilder, p: DocxParagraph) {
        sb.append("<w:p>")
        if (p.pageBreakBefore) sb.append("<w:pPr><w:pageBreakBefore/></w:pPr>")
        sb.append("<w:r>")
        if (p.bold || p.fontSizePt != null) {
            sb.append("<w:rPr>")
            if (p.bold) sb.append("<w:b/><w:bCs/>")
            p.fontSizePt?.let {
                val halfPoints = (it * 2).toInt().coerceIn(2, 400)
                sb.append("""<w:sz w:val="$halfPoints"/><w:szCs w:val="$halfPoints"/>""")
            }
            sb.append("</w:rPr>")
        }
        sb.append("""<w:t xml:space="preserve">""").append(escapeXml(p.text)).append("</w:t>")
        sb.append("</w:r></w:p>")
    }

    private fun appendTable(sb: StringBuilder, table: DocxTable) {
        val columns = table.rows.maxOfOrNull { it.size } ?: return
        if (columns == 0) return
        val cellWidth = CONTENT_WIDTH_TWIPS / columns
        sb.append("<w:tbl><w:tblPr>")
        sb.append("""<w:tblW w:w="$CONTENT_WIDTH_TWIPS" w:type="dxa"/>""")
        sb.append("<w:tblBorders>")
        for (side in listOf("top", "left", "bottom", "right", "insideH", "insideV")) {
            sb.append("""<w:$side w:val="single" w:sz="4" w:space="0" w:color="808080"/>""")
        }
        sb.append("</w:tblBorders>")
        sb.append("""<w:tblLayout w:type="fixed"/><w:tblCellMar><w:left w:w="80" w:type="dxa"/><w:right w:w="80" w:type="dxa"/></w:tblCellMar>""")
        sb.append("</w:tblPr><w:tblGrid>")
        repeat(columns) { sb.append("""<w:gridCol w:w="$cellWidth"/>""") }
        sb.append("</w:tblGrid>")
        for (row in table.rows) {
            sb.append("<w:tr>")
            for (c in 0 until columns) {
                val text = row.getOrElse(c) { "" }
                sb.append("""<w:tc><w:tcPr><w:tcW w:w="$cellWidth" w:type="dxa"/></w:tcPr>""")
                sb.append("""<w:p><w:pPr><w:spacing w:after="0"/></w:pPr><w:r><w:t xml:space="preserve">""")
                sb.append(escapeXml(text))
                sb.append("</w:t></w:r></w:p></w:tc>")
            }
            sb.append("</w:tr>")
        }
        // Word wants a paragraph after a table; it also gives some space.
        sb.append("</w:tbl><w:p/>")
    }

    private fun appendImage(sb: StringBuilder, image: DocxImage, number: Int) {
        var w = image.widthPt.coerceAtLeast(1f)
        var h = image.heightPt.coerceAtLeast(1f)
        if (w > CONTENT_WIDTH_PT) {
            h *= CONTENT_WIDTH_PT / w
            w = CONTENT_WIDTH_PT
        }
        if (h > MAX_IMAGE_HEIGHT_PT) {
            w *= MAX_IMAGE_HEIGHT_PT / h
            h = MAX_IMAGE_HEIGHT_PT
        }
        val cx = (w * EMU_PER_PT).toLong()
        val cy = (h * EMU_PER_PT).toLong()
        sb.append("<w:p><w:r><w:drawing>")
        sb.append("""<wp:inline distT="0" distB="0" distL="0" distR="0"><wp:extent cx="$cx" cy="$cy"/>""")
        sb.append("""<wp:docPr id="$number" name="Picture $number"/>""")
        sb.append("""<a:graphic><a:graphicData uri="$PIC_NS"><pic:pic>""")
        sb.append("""<pic:nvPicPr><pic:cNvPr id="$number" name="image$number.jpeg"/><pic:cNvPicPr/></pic:nvPicPr>""")
        sb.append("""<pic:blipFill><a:blip r:embed="rIdImg$number"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>""")
        sb.append("""<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm>""")
        sb.append("""<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>""")
        sb.append("</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>")
    }

    /** Escapes XML special characters and drops characters XML 1.0 does not allow. */
    fun escapeXml(text: String): String {
        val sb = StringBuilder(text.length + 16)
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            i += Character.charCount(cp)
            val allowed = cp == 0x9 || cp == 0xA || cp == 0xD ||
                cp in 0x20..0xD7FF || cp in 0xE000..0xFFFD || cp in 0x10000..0x10FFFF
            if (!allowed) continue
            when (cp) {
                '&'.code -> sb.append("&amp;")
                '<'.code -> sb.append("&lt;")
                '>'.code -> sb.append("&gt;")
                '"'.code -> sb.append("&quot;")
                else -> sb.appendCodePoint(cp)
            }
        }
        return sb.toString()
    }

    private fun ZipOutputStream.putText(name: String, content: String) {
        putNextEntry(ZipEntry(name))
        write(content.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun documentRels(imageCount: Int): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        sb.append("""<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        for (n in 1..imageCount) {
            sb.append("""<Relationship Id="rIdImg$n" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/image$n.jpeg"/>""")
        }
        sb.append("</Relationships>")
        return sb.toString()
    }

    private const val CONTENT_TYPES =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
            """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
            """<Default Extension="xml" ContentType="application/xml"/>""" +
            """<Default Extension="jpeg" ContentType="image/jpeg"/>""" +
            """<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""" +
            """<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""" +
            """</Types>"""

    private const val ROOT_RELS =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>""" +
            """</Relationships>"""

    private const val STYLES =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<w:styles xmlns:w="$W_NS"><w:docDefaults><w:rPrDefault><w:rPr>""" +
            """<w:rFonts w:ascii="Calibri" w:hAnsi="Calibri" w:eastAsia="Calibri" w:cs="Calibri"/>""" +
            """<w:sz w:val="22"/><w:szCs w:val="22"/><w:lang w:val="en-US"/></w:rPr></w:rPrDefault>""" +
            """<w:pPrDefault><w:pPr><w:spacing w:after="120" w:line="276" w:lineRule="auto"/></w:pPr></w:pPrDefault>""" +
            """</w:docDefaults></w:styles>"""
}
