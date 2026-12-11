package com.adeelit.pdf.feature.rotate

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RotationPlanTest {

    @Test
    fun rotateAll_right_thenLeft_returnsToStart() {
        val start = RotationPlan.empty(3)
        val right = RotationPlan.rotateAll(start, 90)
        assertThat(right).containsExactly(90, 90, 90).inOrder()
        assertThat(RotationPlan.rotateAll(right, -90)).isEqualTo(start)
    }

    @Test
    fun rotateAll_left_wrapsTo270() {
        assertThat(RotationPlan.rotateAll(RotationPlan.empty(2), -90)).containsExactly(270, 270).inOrder()
    }

    @Test
    fun rotatePage_changesOnlyThatPage_andFourTapsReset() {
        var plan = RotationPlan.empty(3)
        repeat(4) { plan = RotationPlan.rotatePage(plan, 1, 90) }
        assertThat(plan).containsExactly(0, 0, 0).inOrder()
        plan = RotationPlan.rotatePage(plan, 1, 90)
        assertThat(plan).containsExactly(0, 90, 0).inOrder()
    }

    @Test
    fun rotatePage_outOfRange_changesNothing() {
        val plan = RotationPlan.empty(2)
        assertThat(RotationPlan.rotatePage(plan, 5, 90)).isEqualTo(plan)
        assertThat(RotationPlan.rotatePage(plan, -1, 90)).isEqualTo(plan)
    }

    @Test
    fun toEngineMap_listsOnlyChangedPages() {
        val map = RotationPlan.toEngineMap(listOf(0, 90, 0, 270))
        assertThat(map).containsExactly(1, 90, 3, 270)
    }

    @Test
    fun buttonLabel_describesWhatHappens() {
        assertThat(RotationPlan.buttonLabel(listOf(0, 0, 0))).isEqualTo("Rotate pages")
        assertThat(RotationPlan.buttonLabel(listOf(90, 90, 90))).isEqualTo("Rotate 3 pages")
        assertThat(RotationPlan.buttonLabel(listOf(90))).isEqualTo("Rotate 1 page")
        assertThat(RotationPlan.buttonLabel(listOf(90, 0, 180, 0, 0))).isEqualTo("Rotate 2 of 5 pages")
    }
}
