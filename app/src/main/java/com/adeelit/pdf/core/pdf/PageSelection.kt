package com.adeelit.pdf.core.pdf

/** Helpers for choosing pages on a grid. Page numbers are zero-based indexes. */
object PageSelection {

    fun all(pageCount: Int): Set<Int> = (0 until pageCount.coerceAtLeast(0)).toSet()

    /** Pages 1, 3, 5, ... (as people count them). */
    fun odd(pageCount: Int): Set<Int> = all(pageCount).filter { it % 2 == 0 }.toSet()

    /** Pages 2, 4, 6, ... (as people count them). */
    fun even(pageCount: Int): Set<Int> = all(pageCount).filter { it % 2 == 1 }.toSet()

    fun toggle(selected: Set<Int>, index: Int): Set<Int> =
        if (index in selected) selected - index else selected + index

    /** Short description like "pages 1-3, 5" for messages. */
    fun describe(selected: Set<Int>): String {
        if (selected.isEmpty()) return "no pages"
        val sorted = selected.sorted()
        val parts = mutableListOf<String>()
        var start = sorted.first()
        var prev = start
        for (i in sorted.drop(1)) {
            if (i == prev + 1) { prev = i; continue }
            parts += if (start == prev) "${start + 1}" else "${start + 1}-${prev + 1}"
            start = i; prev = i
        }
        parts += if (start == prev) "${start + 1}" else "${start + 1}-${prev + 1}"
        return (if (sorted.size == 1) "page " else "pages ") + parts.joinToString(", ")
    }
}
