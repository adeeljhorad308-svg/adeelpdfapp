package com.adeelit.pdf.feature.imagesepdf

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ImageListOpsTest {

    @Test
    fun moveEarlier_swapsWithPrevious() {
        assertThat(ImageListOps.moveEarlier(listOf("a", "b", "c"), "c")).containsExactly("a", "c", "b").inOrder()
    }

    @Test
    fun moveEarlier_firstItemStays() {
        assertThat(ImageListOps.moveEarlier(listOf("a", "b"), "a")).containsExactly("a", "b").inOrder()
    }

    @Test
    fun moveLater_swapsWithNext() {
        assertThat(ImageListOps.moveLater(listOf("a", "b", "c"), "a")).containsExactly("b", "a", "c").inOrder()
    }

    @Test
    fun moveLater_lastItemStays() {
        assertThat(ImageListOps.moveLater(listOf("a", "b"), "b")).containsExactly("a", "b").inOrder()
    }

    @Test
    fun unknownItem_changesNothing() {
        assertThat(ImageListOps.moveLater(listOf("a", "b"), "z")).containsExactly("a", "b").inOrder()
        assertThat(ImageListOps.moveEarlier(listOf("a", "b"), "z")).containsExactly("a", "b").inOrder()
    }
}
