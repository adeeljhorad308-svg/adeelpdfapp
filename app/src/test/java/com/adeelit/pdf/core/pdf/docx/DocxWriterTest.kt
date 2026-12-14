package com.adeelit.pdf.core.pdf.docx

import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.zip.ZipFile

class DocxWriterTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun write_createsZipWithAllRequiredParts() {
        val file = temp.newFile("out.docx")
        DocxWriter.write(listOf(DocxParagraph("Hello world")), file)

        ZipFile(file).use { zip ->
            val names = zip.entries().toList().map { it.name }
            assertThat(names).containsAtLeast(
                "[Content_Types].xml", "_rels/.rels", "word/document.xml", "word/styles.xml", "word/_rels/document.xml.rels"
            )
            assertThat(names.first()).isEqualTo("[Content_Types].xml")
            val doc = zip.getInputStream(zip.getEntry("word/document.xml")).readBytes().toString(Charsets.UTF_8)
            assertThat(doc).contains("Hello world")
            assertThat(doc).contains("<w:document")
            assertThat(doc).contains("</w:document>")
        }
    }

    @Test
    fun documentXml_writesBoldSizeAndPageBreak() {
        val xml = DocxWriter.documentXml(
            listOf(
                DocxParagraph("Title", bold = true, fontSizePt = 20f),
                DocxParagraph("Second page", pageBreakBefore = true)
            )
        )
        assertThat(xml).contains("<w:b/>")
        assertThat(xml).contains("""<w:sz w:val="40"/>""")
        assertThat(xml).contains("<w:pageBreakBefore/>")
        assertThat(xml.indexOf("Title")).isLessThan(xml.indexOf("Second page"))
    }

    @Test
    fun documentXml_writesRunsWithItalicColorMonospaceAndLayout() {
        val xml = DocxWriter.documentXml(
            listOf(
                DocxParagraph(
                    "a b",
                    runs = listOf(DocxRun("a ", italic = true, colorRgb = 0x1F4E9A), DocxRun("b", mono = true)),
                    align = "center",
                    indentLeftPt = 20f,
                    shaded = true,
                    compact = true
                )
            )
        )
        assertThat(xml).contains("<w:i/>")
        assertThat(xml).contains("""<w:color w:val="1F4E9A"/>""")
        assertThat(xml).contains("Courier New")
        assertThat(xml).contains("""<w:jc w:val="center"/>""")
        assertThat(xml).contains("""<w:ind w:left="400"/>""")
        assertThat(xml).contains("""w:fill="F1F3F5"""")
        assertThat(xml).contains("""<w:spacing w:after="0" """)
    }

    @Test
    fun escapeXml_escapesSpecialCharsAndDropsInvalidOnes() {
        assertThat(DocxWriter.escapeXml("a & b < c > \"d\"")).isEqualTo("a &amp; b &lt; c &gt; &quot;d&quot;")
        assertThat(DocxWriter.escapeXml("x\u0000y\u0008z")).isEqualTo("xyz")
        assertThat(DocxWriter.escapeXml("tab\tok")).isEqualTo("tab\tok")
        assertThat(DocxWriter.escapeXml("emoji 😀 ok")).isEqualTo("emoji 😀 ok")
    }

    @Test
    fun write_withTableAndImage_writesTableXmlAndMediaPart() {
        val jpeg = temp.newFile("pic.jpeg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val file = temp.newFile("rich.docx")
        DocxWriter.write(
            listOf(
                DocxParagraph("Before"),
                DocxTable(listOf(listOf("A", "B & C"), listOf("1", "2"))),
                DocxImage(jpeg, 200f, 100f)
            ),
            file
        )
        ZipFile(file).use { zip ->
            val names = zip.entries().toList().map { it.name }
            assertThat(names).contains("word/media/image1.jpeg")
            val doc = zip.getInputStream(zip.getEntry("word/document.xml")).readBytes().toString(Charsets.UTF_8)
            assertThat(doc).contains("<w:tbl>")
            assertThat(doc).contains("B &amp; C")
            assertThat(doc).contains("""r:embed="rIdImg1"""")
            assertThat(doc).contains("""<wp:extent cx="2540000" cy="1270000"/>""")
            val rels = zip.getInputStream(zip.getEntry("word/_rels/document.xml.rels")).readBytes().toString(Charsets.UTF_8)
            assertThat(rels).contains("""Id="rIdImg1"""")
            val media = zip.getInputStream(zip.getEntry("word/media/image1.jpeg")).readBytes()
            assertThat(media).isEqualTo(byteArrayOf(1, 2, 3, 4))
        }
    }

    @Test
    fun write_skipsImagesWhoseFileIsMissing() {
        val file = temp.newFile("missing.docx")
        DocxWriter.write(listOf(DocxParagraph("Text"), DocxImage(java.io.File("does-not-exist.jpeg"), 10f, 10f)), file)
        ZipFile(file).use { zip ->
            assertThat(zip.entries().toList().map { it.name }).doesNotContain("word/media/image1.jpeg")
            val doc = zip.getInputStream(zip.getEntry("word/document.xml")).readBytes().toString(Charsets.UTF_8)
            assertThat(doc).doesNotContain("<w:drawing>")
        }
    }

    @Test
    fun documentXml_scalesWideImagesToThePageWidth() {
        val xml = DocxWriter.documentXml(listOf(DocxImage(java.io.File("a.jpeg"), 963.8f, 481.9f)))
        // 963.8 pt wide is halved to about 481.9 pt = about 6,120,130 EMU; the height halves too.
        val cx = Regex("""cx="(\d+)"""").find(xml)!!.groupValues[1].toLong()
        val cy = Regex("""cy="(\d+)"""").find(xml)!!.groupValues[1].toLong()
        assertThat(cx).isIn(com.google.common.collect.Range.closed(6_119_000L, 6_121_000L))
        assertThat(cy).isIn(com.google.common.collect.Range.closed(3_059_000L, 3_061_000L))
    }

    @Test
    fun documentXml_keepsUrduAndOtherUnicodeText() {
        val xml = DocxWriter.documentXml(listOf(DocxParagraph("پاکستان")))
        assertThat(xml).contains("پاکستان")
    }
}
