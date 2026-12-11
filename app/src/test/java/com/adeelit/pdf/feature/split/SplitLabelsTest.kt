package com.adeelit.pdf.feature.split

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SplitLabelsTest {

    @Test
    fun splitFileCount_roundsUp() {
        assertThat(splitFileCount(5, 2)).isEqualTo(3)
        assertThat(splitFileCount(5, 1)).isEqualTo(5)
        assertThat(splitFileCount(5, 10)).isEqualTo(1)
        assertThat(splitFileCount(0, 3)).isEqualTo(1)
        assertThat(splitFileCount(4, 0)).isEqualTo(4)
    }
}
