package com.adeelit.pdf.core.pdf.docx

import kotlin.math.max
import kotlin.math.min

/** A rectangle on a page in points, measured from the top-left corner of the page. */
data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val area: Float get() = max(width, 0f) * max(height, 0f)

    fun union(o: Box) = Box(min(left, o.left), min(top, o.top), max(right, o.right), max(bottom, o.bottom))

    fun expand(by: Float) = Box(left - by, top - by, right + by, bottom + by)

    fun intersects(o: Box) = left <= o.right && o.left <= right && top <= o.bottom && o.top <= bottom

    /** The part of this box that lies inside [o], as a share (0..1) of this box; thin lines count by their length. */
    fun shareInside(o: Box): Float {
        val w = max(width, 1f)
        val h = max(height, 1f)
        val iw = min(right, o.right) - max(left, o.left)
        val ih = min(bottom, o.bottom) - max(top, o.top)
        if (!intersects(o)) return 0f
        val fw = if (width < 1f) 1f else (iw / w).coerceIn(0f, 1f)
        val fh = if (height < 1f) 1f else (ih / h).coerceIn(0f, 1f)
        return fw * fh
    }

    fun contains(x: Float, y: Float) = x in left..right && y in top..bottom
}

/** A path drawn on a page. [figureLike] paths have curves or slanted lines, which tables and code boxes never have. */
data class PathBox(val box: Box, val figureLike: Boolean)

/**
 * Finds diagrams drawn with lines, curves and shapes. Such a drawing is not a picture inside the PDF, so it would be lost
 * in Word. Paths with curves or slanted lines that lie close together form one figure; plain boxes and lines that sit
 * inside the figure are added to it. Rulers, table borders and code boxes (straight lines only) are never figures.
 */
object FigureClusters {
    private const val GAP = 6f
    private const val MIN_FIGURE_PATHS = 2
    private const val MIN_WIDTH = 36f
    private const val MIN_HEIGHT = 24f
    private const val MAX_PAGE_SHARE = 0.85f

    fun find(paths: List<PathBox>, pageWidth: Float, pageHeight: Float): List<Box> {
        val seeds = paths.filter { it.figureLike && it.box.width <= pageWidth * 0.98f }
        if (seeds.size < MIN_FIGURE_PATHS) return emptyList()

        class Cluster(var box: Box, var count: Int)

        val clusters = ArrayList<Cluster>()
        for (seed in seeds) {
            var current = Cluster(seed.box, 1)
            var merged = true
            while (merged) {
                merged = false
                val touching = clusters.firstOrNull { it.box.expand(GAP).intersects(current.box) }
                if (touching != null) {
                    clusters.remove(touching)
                    current = Cluster(current.box.union(touching.box), current.count + touching.count)
                    merged = true
                }
            }
            clusters += current
        }

        // Plain boxes and lines that sit mostly inside a figure belong to it.
        val plain = paths.filter { !it.figureLike && it.box.width <= pageWidth * 0.9f && it.box.height <= pageHeight * 0.9f }
        var changed = true
        var rounds = 0
        while (changed && rounds < 8) {
            changed = false
            rounds++
            for (p in plain) {
                for (c in clusters) {
                    val zone = c.box.expand(GAP)
                    if (p.box.shareInside(zone) >= 0.5f && p.box.union(c.box) != c.box) {
                        c.box = p.box.union(c.box)
                        changed = true
                    }
                }
            }
            // Clusters that now touch become one.
            var i = 0
            while (i < clusters.size) {
                var j = i + 1
                while (j < clusters.size) {
                    if (clusters[i].box.expand(GAP).intersects(clusters[j].box)) {
                        clusters[i] = Cluster(clusters[i].box.union(clusters[j].box), clusters[i].count + clusters[j].count)
                        clusters.removeAt(j)
                        changed = true
                    } else {
                        j++
                    }
                }
                i++
            }
        }

        val pageArea = pageWidth * pageHeight
        return clusters
            .filter { it.count >= MIN_FIGURE_PATHS }
            .map { it.box }
            .filter { it.width >= MIN_WIDTH && it.height >= MIN_HEIGHT && it.area <= pageArea * MAX_PAGE_SHARE }
            .map { clampTo(it, pageWidth, pageHeight) }
            .sortedBy { it.top }
    }

    private fun clampTo(b: Box, w: Float, h: Float) =
        Box(max(b.left, 0f), max(b.top, 0f), min(b.right, w), min(b.bottom, h))
}
