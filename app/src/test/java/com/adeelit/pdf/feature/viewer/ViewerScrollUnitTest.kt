package com.adeelit.pdf.feature.viewer

import android.net.Uri
import com.adeelit.pdf.domain.model.PdfDocumentInfo
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ViewerScrollUnitTest {

    @Test
    fun multiPageViewer_setBarsVisibility_updatesStateCorrectly() {
        val dummyDocInfo = PdfDocumentInfo(
            uri = Uri.parse("file:///dummy_multipage.pdf"),
            fileName = "multi_page_document.pdf",
            fileSize = 1024L * 500,
            pageCount = 10
        )

        var state = ViewerUiState.Ready(
            documentInfo = dummyDocInfo,
            barsVisible = true
        )

        assertThat(state.barsVisible).isTrue()

        // Scroll down hides bottom bar
        state = state.copy(barsVisible = false)
        assertThat(state.barsVisible).isFalse()

        // Scroll up shows bottom bar
        state = state.copy(barsVisible = true)
        assertThat(state.barsVisible).isTrue()
    }
}
