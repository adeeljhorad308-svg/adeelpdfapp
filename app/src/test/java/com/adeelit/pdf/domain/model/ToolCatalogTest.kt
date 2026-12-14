package com.adeelit.pdf.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ToolCatalogTest {

    @Test
    fun searchTools_englishKeywords_returnsMatchingTools() {
        val rotateResults = ToolCatalog.searchTools("rotate")
        assertThat(rotateResults).contains(ToolCatalog.ROTATE)

        val mergeResults = ToolCatalog.searchTools("merge")
        assertThat(mergeResults).contains(ToolCatalog.MERGE)

        val compressResults = ToolCatalog.searchTools("compress")
        assertThat(compressResults).contains(ToolCatalog.COMPRESS)
    }

    @Test
    fun searchTools_urduKeywords_returnsMatchingTools() {
        val urduMergeResults = ToolCatalog.searchTools("ایکجا")
        assertThat(urduMergeResults).contains(ToolCatalog.MERGE)

        val urduCompressResults = ToolCatalog.searchTools("چھوٹا")
        assertThat(urduCompressResults).contains(ToolCatalog.COMPRESS)

        val urduRotateResults = ToolCatalog.searchTools("گھمائیں")
        assertThat(urduRotateResults).contains(ToolCatalog.ROTATE)
    }

    @Test
    fun searchTools_romanUrduKeywords_returnsMatchingTools() {
        val romanMergeResults = ToolCatalog.searchTools("jorna")
        assertThat(romanMergeResults).contains(ToolCatalog.MERGE)

        val romanCompressResults = ToolCatalog.searchTools("chota")
        assertThat(romanCompressResults).contains(ToolCatalog.COMPRESS)

        val romanRotateResults = ToolCatalog.searchTools("ghumana")
        assertThat(romanRotateResults).contains(ToolCatalog.ROTATE)
    }

    @Test
    fun searchTools_fullToolNames_findEveryTool() {
        val names = mapOf(
            "Rotate PDF" to ToolCatalog.ROTATE,
            "Merge PDF" to ToolCatalog.MERGE,
            "Split PDF" to ToolCatalog.SPLIT,
            "Compress PDF" to ToolCatalog.COMPRESS,
            "Images to PDF" to ToolCatalog.IMAGES_TO_PDF,
            "Scan to PDF" to ToolCatalog.SCAN,
            "PDF to Images" to ToolCatalog.PDF_TO_IMAGES,
            "Organize Pages" to ToolCatalog.ORGANIZE,
            "Protect PDF" to ToolCatalog.PROTECT,
            "Unlock PDF" to ToolCatalog.UNLOCK,
            "Watermark PDF" to ToolCatalog.WATERMARK,
            "Page Numbers" to ToolCatalog.PAGE_NUMBERS,
            "Sign PDF" to ToolCatalog.SIGN,
            "Extract Text (OCR)" to ToolCatalog.OCR,
            "PDF to Word" to ToolCatalog.PDF_TO_WORD,
            "PDF Viewer" to ToolCatalog.VIEWER
        )
        names.forEach { (name, tool) ->
            assertThat(ToolCatalog.searchTools(name)).contains(tool)
            assertThat(ToolCatalog.searchTools(name.uppercase())).contains(tool)
            assertThat(ToolCatalog.searchTools("  $name  ")).contains(tool)
            assertThat(ToolCatalog.searchTools(name)[0]).isEqualTo(tool)
        }
    }

    @Test
    fun searchTools_wordsInAnyOrder_andPartialWords() {
        assertThat(ToolCatalog.searchTools("numbers page")).contains(ToolCatalog.PAGE_NUMBERS)
        assertThat(ToolCatalog.searchTools("page n")).contains(ToolCatalog.PAGE_NUMBERS)
        assertThat(ToolCatalog.searchTools("images pdf")).containsAtLeast(ToolCatalog.IMAGES_TO_PDF, ToolCatalog.PDF_TO_IMAGES)
        assertThat(ToolCatalog.searchTools("text")).contains(ToolCatalog.OCR)
    }

    @Test
    fun searchTools_noMatch_returnsEmpty() {
        assertThat(ToolCatalog.searchTools("zzzzqqq")).isEmpty()
    }

    @Test
    fun homeGroups_haveNoDuplicatesAndExcludeScanAndViewer() {
        val all = ToolCatalog.HOME_GROUPS.flatMap { it.second }
        assertThat(all).containsNoDuplicates()
        assertThat(all).doesNotContain(ToolCatalog.SCAN)
        assertThat(all).doesNotContain(ToolCatalog.VIEWER)
        assertThat(all.size).isEqualTo(14)
    }

    @Test
    fun searchTools_wordAndDocx_findPdfToWord() {
        assertThat(ToolCatalog.searchTools("word")).contains(ToolCatalog.PDF_TO_WORD)
        assertThat(ToolCatalog.searchTools("docx")).contains(ToolCatalog.PDF_TO_WORD)
        assertThat(ToolCatalog.searchTools("editable")).contains(ToolCatalog.PDF_TO_WORD)
    }

    @Test
    fun searchTools_word_ranksPdfToWordAbovePasswordTools() {
        // "word" also appears inside "password" (Protect / Unlock); the real Word tool must come first.
        assertThat(ToolCatalog.searchTools("word")[0]).isEqualTo(ToolCatalog.PDF_TO_WORD)
    }

    @Test
    fun searchTools_emptyQuery_returnsAllToolsInDebug() {
        val results = ToolCatalog.searchTools("", isDebug = true)
        assertThat(results.size).isEqualTo(ToolCatalog.ALL_TOOLS.size)
    }

    @Test
    fun searchTools_emptyQuery_returnsOnlyAvailableToolsInRelease() {
        val results = ToolCatalog.searchTools("", isDebug = false)
        val expected = ToolCatalog.ALL_TOOLS.filter { it.isAvailable }
        assertThat(results).isEqualTo(expected)
    }
}
