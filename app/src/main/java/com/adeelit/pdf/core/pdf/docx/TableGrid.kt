package com.adeelit.pdf.core.pdf.docx

/** A table found from its ruled lines: its outline and the x positions of its column borders and y positions of its row borders. */
data class Grid(val box: Box, val xs: List<Float>, val ys: List<Float>) {
    val columns: Int get() = xs.size - 1
    val rows: Int get() = ys.size - 1

    /** Column and row of the cell that holds the point, or null when it is outside the table. */
    fun cellAt(x: Float, y: Float): Pair<Int, Int>? {
        if (!box.contains(x, y)) return null
        val col = (0 until columns).firstOrNull { x >= xs[it] - 0.5f && x < xs[it + 1] + 0.5f } ?: return null
        val row = (0 until rows).firstOrNull { y >= ys[it] - 0.5f && y < ys[it + 1] + 0.5f } ?: return null
        return col to row
    }
}

/** A drawn path used to find tables: its box, and whether it was stroked (an outline) rather than only filled. */
data class RuleBox(val box: Box, val stroked: Boolean)

/**
 * Finds tables that are drawn with ruled lines. Thin boxes are lines; stroked boxes are cell outlines whose four edges are
 * lines. Lines that touch form one table; its distinct vertical and horizontal lines give the columns and rows.
 */
object TableGrid {
    private const val THIN = 1.8f
    private const val MIN_LINE = 8f
    private const val TOUCH = 2f
    private const val MERGE = 2.5f

    fun find(paths: List<RuleBox>): List<Grid> {
        val lines = ArrayList<Box>()
        for (p in paths) {
            val b = p.box
            val thinH = b.height <= THIN && b.width >= MIN_LINE
            val thinV = b.width <= THIN && b.height >= MIN_LINE
            when {
                thinH || thinV -> lines += b
                p.stroked && b.width >= MIN_LINE && b.height >= MIN_LINE -> {
                    // The outline of a cell: its four edges.
                    lines += Box(b.left, b.top, b.right, b.top)
                    lines += Box(b.left, b.bottom, b.right, b.bottom)
                    lines += Box(b.left, b.top, b.left, b.bottom)
                    lines += Box(b.right, b.top, b.right, b.bottom)
                }
            }
        }
        if (lines.size < 4) return emptyList()

        // Group lines that touch each other.
        val parent = IntArray(lines.size) { it }
        fun root(i: Int): Int {
            var r = i
            while (parent[r] != r) r = parent[r]
            var c = i
            while (parent[c] != r) { val n = parent[c]; parent[c] = r; c = n }
            return r
        }
        for (i in lines.indices) {
            for (j in i + 1 until lines.size) {
                if (lines[i].expand(TOUCH).intersects(lines[j])) parent[root(i)] = root(j)
            }
        }
        val groups = lines.indices.groupBy { root(it) }.values

        val grids = ArrayList<Grid>()
        for (g in groups) {
            val segs = g.map { lines[it] }
            val box = segs.reduce { a, b -> a.union(b) }
            val vertical = segs.filter { it.width <= THIN && it.height > it.width }
            val horizontal = segs.filter { it.height <= THIN && it.width >= it.height }
            val xs = distinct(vertical.map { (it.left + it.right) / 2 } + listOf(box.left, box.right))
            val ys = distinct(horizontal.map { (it.top + it.bottom) / 2 } + listOf(box.top, box.bottom))
            if (xs.size >= 3 && ys.size >= 3 && box.width >= 40f && box.height >= 20f) {
                grids += Grid(box, xs, ys)
            }
        }
        return grids.sortedBy { it.box.top }
    }

    /** Sorted values where values closer than a small gap count as one. */
    private fun distinct(values: List<Float>): List<Float> {
        val out = ArrayList<Float>()
        for (v in values.sorted()) {
            if (out.isEmpty() || v - out.last() > MERGE) out += v
        }
        return out
    }

    /** True when the table is mostly covered by [other] (used to leave diagrams alone). */
    fun mostlyInside(grid: Grid, other: Box): Boolean = grid.box.shareInside(other) >= 0.5f

}
