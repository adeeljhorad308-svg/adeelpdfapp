package com.adeelit.pdf.feature.organize

/** Pure list operations for the Organize screen. The list holds original page indexes in their new order. */
object OrganizeOps {

    /** Moves [pageId] one place towards the start. */
    fun moveEarlier(order: List<Int>, pageId: Int): List<Int> {
        val pos = order.indexOf(pageId)
        if (pos <= 0) return order
        return order.toMutableList().also { it.removeAt(pos); it.add(pos - 1, pageId) }
    }

    /** Moves [pageId] one place towards the end. */
    fun moveLater(order: List<Int>, pageId: Int): List<Int> {
        val pos = order.indexOf(pageId)
        if (pos < 0 || pos >= order.size - 1) return order
        return order.toMutableList().also { it.removeAt(pos); it.add(pos + 1, pageId) }
    }

    /** Removes the pages in [ids] but never empties the document: at least one page always stays. */
    fun delete(order: List<Int>, ids: Set<Int>): List<Int> {
        val remaining = order.filter { it !in ids }
        return if (remaining.isEmpty()) order else remaining
    }

    /** Adds 90 degrees to each page in [ids]. */
    fun rotate(rotations: Map<Int, Int>, ids: Set<Int>): Map<Int, Int> {
        if (ids.isEmpty()) return rotations
        val result = rotations.toMutableMap()
        for (id in ids) {
            val turned = ((result[id] ?: 0) + 90) % 360
            if (turned == 0) result.remove(id) else result[id] = turned
        }
        return result
    }

    /** True when saving would produce something different from the original file. */
    fun hasChanges(order: List<Int>, rotations: Map<Int, Int>, originalPageCount: Int): Boolean =
        rotations.isNotEmpty() || order != (0 until originalPageCount).toList()
}
