package com.adeelit.pdf.core.pdf

object PageRangeParser {

    /**
     * Parses a page range string (e.g. "1, 3-5, 8") into a 0-indexed set of page indices.
     * Pages in the input string are 1-based.
     *
     * @param input Raw range string entered by user.
     * @param totalPages Total pages in the PDF document.
     * @return Set of 0-based page indices.
     */
    fun parsePageRanges(input: String, totalPages: Int): Set<Int> {
        if (input.isBlank() || totalPages <= 0) return emptySet()

        val pages = mutableSetOf<Int>()
        val parts = input.split(",", ";", " ")

        for (part in parts) {
            val trimmed = part.trim()
            if (trimmed.isEmpty()) continue

            if (trimmed.contains("-")) {
                val rangeParts = trimmed.split("-")
                if (rangeParts.size == 2) {
                    val start = rangeParts[0].trim().toIntOrNull()
                    val end = rangeParts[1].trim().toIntOrNull()
                    if (start != null && end != null && start <= end) {
                        for (p in start..end) {
                            if (p in 1..totalPages) {
                                pages.add(p - 1)
                            }
                        }
                    }
                }
            } else {
                val p = trimmed.toIntOrNull()
                if (p != null && p in 1..totalPages) {
                    pages.add(p - 1)
                }
            }
        }
        return pages
    }
}
