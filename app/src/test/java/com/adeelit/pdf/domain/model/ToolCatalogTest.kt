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
