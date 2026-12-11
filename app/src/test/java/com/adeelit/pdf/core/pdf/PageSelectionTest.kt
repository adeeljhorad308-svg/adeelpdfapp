package com.adeelit.pdf.core.pdf

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PageSelectionTest {

    @Test
    fun presets() {
        assertThat(PageSelection.all(4)).containsExactly(0, 1, 2, 3)
        assertThat(PageSelection.odd(5)).containsExactly(0, 2, 4)
        assertThat(PageSelection.even(5)).containsExactly(1, 3)
        assertThat(PageSelection.all(0)).isEmpty()
    }

    @Test
    fun toggle_addsAndRemoves() {
        val one = PageSelection.toggle(emptySet(), 2)
        assertThat(one).containsExactly(2)
        assertThat(PageSelection.toggle(one, 2)).isEmpty()
    }

    @Test
    fun describe_groupsRuns() {
        assertThat(PageSelection.describe(emptySet())).isEqualTo("no pages")
        assertThat(PageSelection.describe(setOf(0))).isEqualTo("page 1")
        assertThat(PageSelection.describe(setOf(0, 1, 2, 4))).isEqualTo("pages 1-3, 5")
        assertThat(PageSelection.describe(setOf(1, 3))).isEqualTo("pages 2, 4")
    }
}
