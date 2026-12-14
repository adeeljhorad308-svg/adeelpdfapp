package com.adeelit.pdf.feature.pdftoimages

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ExportButtonLabelTest {

    @Test
    fun label_namesTheResult() {
        assertThat(exportButtonLabel(0)).isEqualTo("Export pictures")
        assertThat(exportButtonLabel(1)).isEqualTo("Export 1 picture")
        assertThat(exportButtonLabel(7)).isEqualTo("Export 7 pictures")
    }
}
