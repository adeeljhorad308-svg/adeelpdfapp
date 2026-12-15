package com.adeelit.pdf.core.scan

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ScanSizePlannerTest {

    @Test
    fun fewPagesGetTheTypicalSizeForTheQuality() {
        assertThat(ScanSizePlanner.targetBytesPerPage(ScanQuality.BALANCED, 5)).isEqualTo(250_000L)
        assertThat(ScanSizePlanner.targetBytesPerPage(ScanQuality.HIGH, 10)).isEqualTo(450_000L)
    }

    @Test
    fun twoHundredPagesStayUnderTheBudgetEvenAtHighQuality() {
        val pages = 200
        val total = ScanSizePlanner.targetBytesPerPage(ScanQuality.HIGH, pages) * pages
        assertThat(total).isAtMost(ScanSizePlanner.TOTAL_BUDGET_BYTES)
    }

    @Test
    fun hundredPagesBalancedStayWellUnderTheBudget() {
        val total = ScanSizePlanner.targetBytesPerPage(ScanQuality.BALANCED, 100) * 100
        assertThat(total).isAtMost(ScanSizePlanner.TOTAL_BUDGET_BYTES)
    }

    @Test
    fun pageBudgetNeverDropsBelowTheFloor() {
        assertThat(ScanSizePlanner.targetBytesPerPage(ScanQuality.SMALL, 100_000)).isAtLeast(50_000L)
    }

    @Test
    fun veryLongScansUseSmallerPictures() {
        assertThat(ScanSizePlanner.maxEdgeFor(ScanQuality.HIGH, 10)).isEqualTo(2200)
        assertThat(ScanSizePlanner.maxEdgeFor(ScanQuality.HIGH, 100)).isEqualTo(1650)
        assertThat(ScanSizePlanner.maxEdgeFor(ScanQuality.HIGH, 200)).isEqualTo(1500)
    }

    @Test
    fun unknownQualityNameFallsBackToBalanced() {
        assertThat(ScanQuality.fromName("nonsense")).isEqualTo(ScanQuality.BALANCED)
        assertThat(ScanQuality.fromName("HIGH")).isEqualTo(ScanQuality.HIGH)
    }
}