package com.adeelit.pdf.feature.sign

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SignPlacementTest {

    @Test
    fun drag_movesTheCentre() {
        val moved = SignPlacement(0.5f, 0.5f, 0.3f).transformed(0.1f, -0.2f, 1f)
        assertThat(moved.x).isWithin(0.0001f).of(0.6f)
        assertThat(moved.y).isWithin(0.0001f).of(0.3f)
        assertThat(moved.width).isEqualTo(0.3f)
    }

    @Test
    fun drag_staysOnThePage() {
        val moved = SignPlacement(0.9f, 0.1f, 0.3f).transformed(0.5f, -0.5f, 1f)
        assertThat(moved.x).isEqualTo(1f)
        assertThat(moved.y).isEqualTo(0f)
    }

    @Test
    fun pinch_changesWidthWithinLimits() {
        assertThat(SignPlacement(width = 0.3f).transformed(0f, 0f, 1.5f).width).isWithin(0.0001f).of(0.45f)
        assertThat(SignPlacement(width = 0.3f).transformed(0f, 0f, 10f).width).isEqualTo(SignPlacement.MAX_WIDTH)
        assertThat(SignPlacement(width = 0.3f).transformed(0f, 0f, 0.01f).width).isEqualTo(SignPlacement.MIN_WIDTH)
    }

    @Test
    fun buttonLabel_namesTheResult() {
        assertThat(signButtonLabel("SINGLE", 3, 5)).isEqualTo("Sign page 3")
        assertThat(signButtonLabel("ALL", 1, 5)).isEqualTo("Sign all 5 pages")
        assertThat(signButtonLabel("ALL", 1, 1)).isEqualTo("Sign the page")
        assertThat(signButtonLabel("LAST", 1, 5)).isEqualTo("Sign the last page")
    }

    @Test
    fun previewPage_followsTheChoice() {
        assertThat(signPreviewPage("LAST", 0, 5)).isEqualTo(4)
        assertThat(signPreviewPage("ALL", 3, 5)).isEqualTo(0)
        assertThat(signPreviewPage("SINGLE", 3, 5)).isEqualTo(3)
        assertThat(signPreviewPage("SINGLE", 9, 5)).isEqualTo(4)
    }
}
