package com.adeelit.pdf.core.pdf

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PageRangeParserTest {

    @Test
    fun parsePageRanges_singlePages_returnsCorrectIndices() {
        val result = PageRangeParser.parsePageRanges("1, 3, 5", totalPages = 10)
        assertThat(result).containsExactly(0, 2, 4)
    }

    @Test
    fun parsePageRanges_rangeOfPages_returnsCorrectIndices() {
        val result = PageRangeParser.parsePageRanges("2-4, 7", totalPages = 10)
        assertThat(result).containsExactly(1, 2, 3, 6)
    }

    @Test
    fun parsePageRanges_outOfBoundsPages_ignored() {
        val result = PageRangeParser.parsePageRanges("1, 12, 15-20", totalPages = 5)
        assertThat(result).containsExactly(0)
    }

    @Test
    fun parsePageRanges_emptyInput_returnsEmptySet() {
        val result = PageRangeParser.parsePageRanges("", totalPages = 5)
        assertThat(result).isEmpty()
    }
}
