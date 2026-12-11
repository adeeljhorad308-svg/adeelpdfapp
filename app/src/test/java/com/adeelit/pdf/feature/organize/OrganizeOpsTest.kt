package com.adeelit.pdf.feature.organize

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OrganizeOpsTest {

    private val order = listOf(0, 1, 2, 3)

    @Test
    fun moveEarlier_swapsWithPrevious_andStopsAtStart() {
        assertThat(OrganizeOps.moveEarlier(order, 2)).containsExactly(0, 2, 1, 3).inOrder()
        assertThat(OrganizeOps.moveEarlier(order, 0)).isEqualTo(order)
        assertThat(OrganizeOps.moveEarlier(order, 9)).isEqualTo(order)
    }

    @Test
    fun moveLater_swapsWithNext_andStopsAtEnd() {
        assertThat(OrganizeOps.moveLater(order, 1)).containsExactly(0, 2, 1, 3).inOrder()
        assertThat(OrganizeOps.moveLater(order, 3)).isEqualTo(order)
    }

    @Test
    fun delete_removesPages_butKeepsAtLeastOne() {
        assertThat(OrganizeOps.delete(order, setOf(1, 2))).containsExactly(0, 3).inOrder()
        assertThat(OrganizeOps.delete(order, setOf(0, 1, 2, 3))).isEqualTo(order)
    }

    @Test
    fun rotate_addsNinety_andFourTurnsClear() {
        var map = emptyMap<Int, Int>()
        map = OrganizeOps.rotate(map, setOf(1))
        assertThat(map).containsExactly(1, 90)
        repeat(3) { map = OrganizeOps.rotate(map, setOf(1)) }
        assertThat(map).isEmpty()
    }

    @Test
    fun hasChanges_detectsOrderRotationAndDeletion() {
        assertThat(OrganizeOps.hasChanges(listOf(0, 1, 2), emptyMap(), 3)).isFalse()
        assertThat(OrganizeOps.hasChanges(listOf(1, 0, 2), emptyMap(), 3)).isTrue()
        assertThat(OrganizeOps.hasChanges(listOf(0, 1, 2), mapOf(0 to 90), 3)).isTrue()
        assertThat(OrganizeOps.hasChanges(listOf(0, 2), emptyMap(), 3)).isTrue()
    }
}
