package com.adeelit.pdf.feature.rotate

/** Pure helpers for the per-page rotation the user builds on the Rotate screen (values are 0, 90, 180 or 270). */
object RotationPlan {

    fun normalize(degrees: Int): Int = ((degrees % 360) + 360) % 360

    fun empty(pageCount: Int): List<Int> = List(pageCount.coerceAtLeast(0)) { 0 }

    /** Turns every page by [delta] degrees (use 90 for right, -90 for left). */
    fun rotateAll(rotations: List<Int>, delta: Int): List<Int> = rotations.map { normalize(it + delta) }

    /** Turns one page by [delta] degrees; an out-of-range index changes nothing. */
    fun rotatePage(rotations: List<Int>, index: Int, delta: Int): List<Int> =
        if (index !in rotations.indices) rotations
        else rotations.mapIndexed { i, value -> if (i == index) normalize(value + delta) else value }

    fun changedPageCount(rotations: List<Int>): Int = rotations.count { it != 0 }

    /** Only pages that really change, as page index -> degrees, ready for the engine. */
    fun toEngineMap(rotations: List<Int>): Map<Int, Int> =
        rotations.withIndex().filter { it.value != 0 }.associate { it.index to it.value }

    /** Text for the main button: it says what will happen. */
    fun buttonLabel(rotations: List<Int>): String {
        val changed = changedPageCount(rotations)
        val total = rotations.size
        return when {
            changed == 0 -> "Rotate pages"
            changed == total -> if (total == 1) "Rotate 1 page" else "Rotate $total pages"
            else -> "Rotate $changed of $total pages"
        }
    }
}
