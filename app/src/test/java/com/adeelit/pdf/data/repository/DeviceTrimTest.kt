package com.adeelit.pdf.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

data class DeviceDocInfo(val id: String, val lastSeenAt: Long)

object DeviceTrimHelper {
    fun findOldestDeviceDocIdsToDelete(docs: List<DeviceDocInfo>, maxAllowed: Int = 5): List<String> {
        if (docs.size <= maxAllowed) return emptyList()
        val sorted = docs.sortedBy { it.lastSeenAt }
        return sorted.take(docs.size - maxAllowed).map { it.id }
    }
}

class DeviceTrimTest {

    @Test
    fun testFiveOrFewerDevicesKeptWithoutDeletion() {
        val docs = listOf(
            DeviceDocInfo("d1", 1000L),
            DeviceDocInfo("d2", 2000L),
            DeviceDocInfo("d3", 3000L)
        )
        val toDelete = DeviceTrimHelper.findOldestDeviceDocIdsToDelete(docs, 5)
        assertTrue("No docs should be deleted when size <= 5", toDelete.isEmpty())
    }

    @Test
    fun testMoreThanFiveDevicesDeletesOldestDocs() {
        val docs = listOf(
            DeviceDocInfo("d_oldest_1", 1000L),
            DeviceDocInfo("d_oldest_2", 2000L),
            DeviceDocInfo("d3", 3000L),
            DeviceDocInfo("d4", 4000L),
            DeviceDocInfo("d5", 5000L),
            DeviceDocInfo("d6", 6000L),
            DeviceDocInfo("d7_newest", 7000L)
        )
        val toDelete = DeviceTrimHelper.findOldestDeviceDocIdsToDelete(docs, 5)
        assertEquals(2, toDelete.size)
        assertEquals(listOf("d_oldest_1", "d_oldest_2"), toDelete)
    }
}
