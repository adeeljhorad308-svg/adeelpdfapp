package com.adeelit.pdf.core.scan

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** A point in normalised image coordinates (0..1, origin top-left). */
data class Corner(val x: Float, val y: Float)

/** Four document corners in clockwise order starting at the top-left. */
data class DocQuad(val tl: Corner, val tr: Corner, val br: Corner, val bl: Corner) {
    fun toList(): List<Corner> = listOf(tl, tr, br, bl)

    /** Largest per-axis movement of any corner compared with [other] (0..1). */
    fun maxShift(other: DocQuad): Float =
        toList().zip(other.toList()).maxOf { (a, b) -> max(abs(a.x - b.x), abs(a.y - b.y)) }

    fun lerp(target: DocQuad, t: Float): DocQuad {
        fun mix(a: Corner, b: Corner) = Corner(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
        return DocQuad(mix(tl, target.tl), mix(tr, target.tr), mix(br, target.br), mix(bl, target.bl))
    }

    companion object {
        val FULL = DocQuad(Corner(0f, 0f), Corner(1f, 0f), Corner(1f, 1f), Corner(0f, 1f))

        /** A quad slightly inside the frame, used when no document could be found. */
        val INSET = DocQuad(Corner(0.06f, 0.06f), Corner(0.94f, 0.06f), Corner(0.94f, 0.94f), Corner(0.06f, 0.94f))
    }
}

/**
 * Finds the outline of a sheet of paper in a small grey-scale frame using only plain Kotlin
 * (no OpenCV), so it adds nothing to the app size and can be unit tested.
 *
 * Two independent strategies are tried and the better one wins:
 *  1. Edges: strong edges are closed up and everything not reachable from the frame border is
 *     treated as "inside" a shape; the biggest such shape is the document.
 *  2. Brightness: the biggest bright region (paper is usually lighter than its surroundings).
 */
object DocumentDetector {

    /**
     * A found document. [confidence] (0..1) says how sure we are that the outline follows real,
     * continuous edges; [complete] is false when the outline runs into the border of the frame
     * (part of the page is cut off).
     */
    data class Detection(val quad: DocQuad, val confidence: Float, val areaFraction: Float, val complete: Boolean)

    private class Candidate(
        val quad: DocQuad,
        val score: Float,
        val support: Float,
        val area: Float,
        val complete: Boolean,
        val solidity: Float = 1f,
        /** Built from straight lines that already sit on real edges: only polish, never grow outwards. */
        val fromLines: Boolean = false
    )

    /** [luma] is row-major 8-bit brightness of size [w] x [h]. Returns null if no document is found. */
    fun detect(luma: ByteArray, w: Int, h: Int): DocQuad? = detectDetailed(luma, w, h)?.quad

    /** Like [detect] but also reports how trustworthy the result is. */
    /** [fast] trades a little robustness for about half the time (fewer brightness guesses): used for the live preview. */
    fun detectDetailed(luma: ByteArray, w: Int, h: Int, fast: Boolean = false): Detection? {
        if (w < 32 || h < 32 || luma.size < w * h) return null
        val gray = IntArray(w * h) { luma[it].toInt() and 0xFF }
        val smooth = boxBlur(boxBlur(gray, w, h, 2), w, h, 2)
        val mag = normaliseEdges(gradient(smooth, w, h))

        // Several independent guesses (edges, and paper brighter than the desk at different levels).
        val guesses = ArrayList<Candidate>()
        byEdges(smooth, mag, w, h, 0.88)?.let { guesses += it }
        if (!fast) byEdges(smooth, mag, w, h, 0.94)?.let { guesses += it }
        // Printed text makes paper patchy; a heavy blur turns the whole sheet into one even bright area.
        val heavy = boxBlur(boxBlur(gray, w, h, 3), w, h, 3)
        val otsu = otsuThreshold(heavy)
        val levels = LinkedHashSet<Int>()
        levels += otsu
        // Halfway between the desk (the frame's border area) and the brightest paper-like area.
        levels += borderMidLevel(heavy, w, h)
        for (p in 20..85 step (if (fast) 15 else 5)) levels += percentile(heavy, p)
        val taken = ArrayList<Int>()
        for (level in levels) {
            if (taken.any { abs(it - level) < 6 }) continue
            taken += level
            byBrightness(heavy, mag, w, h, level)?.let { guesses += it }
        }
        // Writing, ruled lines and a binding make a page 'busy'; a desk is usually smooth. Helps when paper and desk are equally bright.
        if (!fast) byTexture(gray, mag, w, h)?.let { guesses += it }
        guesses += byLines(gray, w, h, if (fast) LINE_COMBOS_FAST else LINE_COMBOS, if (fast) LINES_PER_GROUP_FAST else LINES_PER_GROUP)
        if (guesses.isEmpty()) return null

        // Snap every guess onto the real paper edges, then keep the one that fits the picture best.
        var best: Candidate? = null
        var bestScore = -1f
        var bestContrast = 1f
        val scored = ArrayList<Pair<Candidate, Float>>()
        // Many guesses land on practically the same outline: polish and score it once, count it every time.
        val seen = ArrayList<Triple<DocQuad, Candidate, Pair<Float, Float>>>()
        for (g in guesses) {
            val twin = seen.firstOrNull { it.first.maxShift(g.quad) < DUPLICATE_SHIFT }
            val c: Candidate
            val total: Float
            val contrast: Float
            if (twin != null) {
                c = twin.second
                total = twin.third.first
                contrast = twin.third.second
            } else {
                val refined = refine(luma, w, h, g.quad)
                c = if (refined === g.quad) g else rescore(g, refined, mag, w, h) ?: g
                val contrastOnly = contrastFactor(smooth, w, h, c.quad)
                val cover = coverageFactor(heavy, w, h, c.quad)
                contrast = contrastOnly * cover
                total = c.support * c.support * Math.pow(c.area.toDouble(), 0.7).toFloat() * min(c.solidity, 1f) * contrast * parallelFactor(c.quad, w, h)
                seen += Triple(g.quad, c, total to contrast)
            }
            scored += c to total
            if (total > bestScore) {
                bestScore = total
                best = c
                bestContrast = contrast
            }
        }
        val chosen = best ?: return null
        val agreed = consensus(chosen, scored, bestScore, w, h)
        return Detection(agreed.quad, chosen.support * bestContrast, agreed.area, agreed.complete)
    }

    /**
     * Several outlines often score almost the same and differ by one wrong line (a pattern in the cloth, a shadow).
     * Instead of trusting whichever line happened to win, each corner is taken as the median over all outlines that
     * score nearly as well and lie close to the winner: one stray line is outvoted by the others.
     */
    private fun consensus(chosen: Candidate, scored: List<Pair<Candidate, Float>>, bestScore: Float, w: Int, h: Int): Candidate {
        val near = scored.filter { it.second >= bestScore * CONSENSUS_SCORE && it.first.quad.maxShift(chosen.quad) <= CONSENSUS_RADIUS }
        if (near.size < 3) return chosen
        val corners = near.map { it.first.quad.toList() }
        fun median(values: List<Float>): Float = values.sorted().let { (it[(it.size - 1) / 2] + it[it.size / 2]) / 2f }
        val merged = List(4) { k ->
            Corner(median(corners.map { it[k].x }), median(corners.map { it[k].y }))
        }
        val quad = DocQuad(merged[0], merged[1], merged[2], merged[3])
        if (!isReasonableQuad(floatArrayOf(merged[0].x * w, merged[0].y * h, merged[1].x * w, merged[1].y * h, merged[2].x * w, merged[2].y * h, merged[3].x * w, merged[3].y * h))) return chosen
        val complete = merged.all { it.x in COMPLETE_MARGIN..(1f - COMPLETE_MARGIN) && it.y in COMPLETE_MARGIN..(1f - COMPLETE_MARGIN) }
        return Candidate(quad, chosen.score, chosen.support, chosen.area, complete, chosen.solidity, chosen.fromLines)
    }

    /**
     * A sheet of paper held in front of a phone has nearly parallel opposite sides. An outline whose top and
     * bottom (or left and right) lean by more than about 7 degrees against each other has usually grown into a
     * bright floor or wall on one side, so it is ranked lower; the penalty never goes below 0.2.
     */
    private fun parallelFactor(q: DocQuad, w: Int, h: Int): Float {
        fun angle(a: Corner, b: Corner): Double = Math.toDegrees(Math.atan2(((b.y - a.y) * h).toDouble(), ((b.x - a.x) * w).toDouble()))
        fun diff(a: Double, b: Double): Double {
            var d = abs(a - b) % 180.0
            if (d > 90.0) d = 180.0 - d
            return d
        }
        val horizontal = diff(angle(q.tl, q.tr), angle(q.bl, q.br))
        val vertical = diff(angle(q.tl, q.bl), angle(q.tr, q.br))
        val lean = max(horizontal, vertical)
        return (1.0 - ((lean - PARALLEL_FREE_DEG) / PARALLEL_SPAN_DEG).coerceIn(0.0, 0.8)).toFloat()
    }

    private const val LINE_COMBOS = 5
    private const val LINE_COMBOS_FAST = 5
    private const val LINES_PER_GROUP = 10
    private const val LINES_PER_GROUP_FAST = 6
    private const val DUPLICATE_SHIFT = 0.004f
    private const val PARALLEL_FREE_DEG = 7.0
    private const val PARALLEL_SPAN_DEG = 16.0

    private const val CONSENSUS_SCORE = 0.95f
    private const val CONSENSUS_RADIUS = 0.15f

    /**
     * Scales gradients up in low-contrast pictures (paper and desk nearly the same shade) so that
     * "a clear edge" means the same thing everywhere.
     */
    private fun normaliseEdges(mag: IntArray): IntArray {
        val hist = IntArray(2048)
        for (v in mag) hist[v.coerceIn(0, 2047)]++
        var acc = 0
        var p97 = 2047
        val target = mag.size * 0.97
        for (v in 0 until 2048) {
            acc += hist[v]
            if (acc >= target) { p97 = v; break }
        }
        val strength = (0.35f * p97).coerceIn(32f, EDGE_STRENGTH.toFloat())
        if (strength >= EDGE_STRENGTH - 0.5f) return mag
        val factor = EDGE_STRENGTH / strength
        return IntArray(mag.size) { min((mag[it] * factor).toInt(), 2047) }
    }

    private class HoughLine(val theta: Float, val rho: Float, val votes: Float)

    /**
     * Finds the page from straight edges: the strongest long straight lines in the picture are
     * combined into four-sided shapes (two roughly horizontal and two roughly vertical lines) and the
     * shape whose four sides all lie on real edges wins. Works when paper and desk are the same shade.
     */
    private fun byLines(gray: IntArray, w: Int, h: Int, keep: Int, linesPerGroup: Int): List<Candidate> {
        val light = boxBlur(gray, w, h, 1)
        val gxs = IntArray(w * h)
        val gys = IntArray(w * h)
        val mg = IntArray(w * h)
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val gx = -light[i - w - 1] - 2 * light[i - 1] - light[i + w - 1] + light[i - w + 1] + 2 * light[i + 1] + light[i + w + 1]
                val gy = -light[i - w - 1] - 2 * light[i - w] - light[i - w + 1] + light[i + w - 1] + 2 * light[i + w] + light[i + w + 1]
                gxs[i] = gx
                gys[i] = gy
                mg[i] = min(abs(gx) + abs(gy), 2047)
            }
        }
        val hist = IntArray(2048)
        for (v in mg) hist[v]++
        var accum = 0
        var edgeT = 2047
        for (v in 0 until 2048) {
            accum += hist[v]
            if (accum >= mg.size * 0.65) { edgeT = v; break }
        }
        edgeT = max(edgeT, 30)

        val nTheta = 90
        val step = Math.PI.toFloat() / nTheta
        val diag = Math.ceil(sqrt((w * w + h * h).toDouble())).toInt()
        val rhoN = 2 * diag + 1
        val acc = FloatArray(nTheta * rhoN)
        val cosT = FloatArray(nTheta) { cos(it * step) }
        val sinT = FloatArray(nTheta) { sin(it * step) }
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                if (mg[i] < edgeT) continue
                var ang = atan2(gys[i].toFloat(), gxs[i].toFloat())
                if (ang < 0f) ang += Math.PI.toFloat()
                if (ang >= Math.PI.toFloat()) ang -= Math.PI.toFloat()
                val b0 = Math.round(ang / step) % nTheta
                val wgt = min(mg[i], 4 * edgeT).toFloat()
                for (d in -1..1) {
                    val b = (b0 + d + nTheta) % nTheta
                    val r = Math.round(x * cosT[b] + y * sinT[b]) + diag
                    acc[b * rhoN + r] += wgt
                }
            }
        }
        // Peaks: smooth over rho, sort, keep the strongest lines that are not copies of each other.
        val minVotes = 0.22f * min(w, h) * edgeT
        val cells = ArrayList<Long>()
        val peakVotes = HashMap<Long, Float>()
        for (b in 0 until nTheta) {
            for (r in 1 until rhoN - 1) {
                val s = acc[b * rhoN + r - 1] + acc[b * rhoN + r] + acc[b * rhoN + r + 1]
                if (s >= minVotes && acc[b * rhoN + r] >= acc[b * rhoN + r - 1] && acc[b * rhoN + r] >= acc[b * rhoN + r + 1]) {
                    val key = b.toLong() * rhoN + r
                    cells += key
                    peakVotes[key] = s
                }
            }
        }
        cells.sortByDescending { peakVotes[it] }
        val lines = ArrayList<HoughLine>()
        for (key in cells) {
            val b = (key / rhoN).toInt()
            val r = (key % rhoN).toInt()
            val theta = b * step
            val rho = (r - diag).toFloat()
            var duplicate = false
            for (l in lines) {
                var d = theta - l.theta
                var lr = l.rho
                if (d > Math.PI / 2) { d -= Math.PI.toFloat(); lr = -lr } else if (d < -Math.PI / 2) { d += Math.PI.toFloat(); lr = -lr }
                if (abs(d) <= 0.10f && abs(rho - lr) <= 5f) { duplicate = true; break }
            }
            if (duplicate) continue
            lines += HoughLine(theta, rho, peakVotes[key] ?: 0f)
            if (lines.size >= 70) break
        }
        val halfPi = (Math.PI / 2).toFloat()
        val tilt = 0.65f
        // Keep the strongest lines but only one per position, so copies of one edge do not crowd out the others.
        fun distinct(group: List<HoughLine>, positionOf: (HoughLine) -> Float, minGap: Float, max: Int): List<HoughLine> {
            val out = ArrayList<HoughLine>()
            for (l in group) {
                if (out.none { abs(positionOf(it) - positionOf(l)) < minGap }) out += l
                if (out.size >= max) break
            }
            return out
        }
        fun yAt0(l: HoughLine, x: Float) = (l.rho - x * cos(l.theta)) / sin(l.theta)
        fun xAt0(l: HoughLine, y: Float) = (l.rho - y * sin(l.theta)) / cos(l.theta)
        val horizontals = distinct(lines.filter { abs(it.theta - halfPi) <= tilt }, { yAt0(it, w / 2f) }, 0.04f * h, linesPerGroup)
        val verticals = distinct(lines.filter { it.theta <= tilt || it.theta >= Math.PI.toFloat() - tilt }, { xAt0(it, h / 2f) }, 0.04f * w, linesPerGroup)
        if (horizontals.size < 2 || verticals.size < 2) return emptyList()

        fun yAt(l: HoughLine, x: Float) = (l.rho - x * cos(l.theta)) / sin(l.theta)
        fun xAt(l: HoughLine, y: Float) = (l.rho - y * sin(l.theta)) / cos(l.theta)
        fun cross(a: HoughLine, b: HoughLine): FloatArray? {
            val det = cos(a.theta) * sin(b.theta) - sin(a.theta) * cos(b.theta)
            if (abs(det) < 0.5f) return null
            val x = (a.rho * sin(b.theta) - b.rho * sin(a.theta)) / det
            val y = (cos(a.theta) * b.rho - cos(b.theta) * a.rho) / det
            return floatArrayOf(x, y)
        }
        val frameArea = w.toFloat() * h
        val slackX = 0.04f * w
        val slackY = 0.04f * h
        fun side(c: FloatArray, k: Int): Float {
            val ax = c[k * 2]; val ay = c[k * 2 + 1]
            val bx = c[((k + 1) % 4) * 2]; val by = c[((k + 1) % 4) * 2 + 1]
            val len = sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay))
            val nx = -(by - ay) / max(len, 1e-3f)
            val ny = (bx - ax) / max(len, 1e-3f)
            val n = max(8, (len / 2f).toInt())
            var hit = 0
            for (s in 0 until n) {
                val tt = 0.04f + 0.92f * (s + 0.5f) / n
                val px = ax + (bx - ax) * tt
                val py = ay + (by - ay) * tt
                var ok = false
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val xx = px.toInt() + dx
                        val yy = py.toInt() + dy
                        if (xx < 1 || yy < 1 || xx >= w - 1 || yy >= h - 1) continue
                        val j = yy * w + xx
                        if (mg[j] < edgeT) continue
                        val gl = sqrt((gxs[j] * gxs[j] + gys[j] * gys[j]).toFloat())
                        if (gl > 0f && abs(gxs[j] * nx + gys[j] * ny) / gl >= 0.85f) { ok = true }
                    }
                }
                if (ok) hit++
            }
            return hit.toFloat() / n
        }

        // sides in order: top, right, bottom, left
        fun cornersOf(s: Array<HoughLine>): FloatArray? {
            val tl = cross(s[0], s[3]) ?: return null
            val tr = cross(s[0], s[1]) ?: return null
            val br = cross(s[2], s[1]) ?: return null
            val bl = cross(s[2], s[3]) ?: return null
            val c = floatArrayOf(tl[0], tl[1], tr[0], tr[1], br[0], br[1], bl[0], bl[1])
            if (c.indices.any { (it % 2 == 0 && (c[it] < -slackX || c[it] > w - 1 + slackX)) || (it % 2 == 1 && (c[it] < -slackY || c[it] > h - 1 + slackY)) }) return null
            for (k in c.indices) c[k] = if (k % 2 == 0) c[k].coerceIn(0f, (w - 1).toFloat()) else c[k].coerceIn(0f, (h - 1).toFloat())
            return if (isReasonableQuad(c)) c else null
        }
        fun candidateOf(c: FloatArray): Candidate? {
            val area = polygonArea(c) / frameArea
            if (area < 0.12f) return null
            // One side may be fuzzy (a spiral binding has no clean edge direction); the other three must be clear.
            // Sides are measured one by one and the outline is dropped as soon as that rule is broken (costly step).
            val sides = FloatArray(4)
            var fuzzy = 0
            for (k in 0 until 4) {
                val s = side(c, k)
                if (s < 0.2f) return null
                if (s < 0.4f && ++fuzzy > 1) return null
                sides[k] = s
            }
            val weakest = sides.min()
            val mean = sides.average().toFloat()
            val q = cornersToQuad(c, w, h)
            val whole = q.toList().all { it.x in COMPLETE_MARGIN..(1f - COMPLETE_MARGIN) && it.y in COMPLETE_MARGIN..(1f - COMPLETE_MARGIN) }
            return Candidate(q, area * mean, (weakest + mean) / 2f, area, whole, 1f, fromLines = true)
        }
        // Is the strip between the old side [k] and the new one as bright as the page (and not a shadow)?
        fun stripIsPaper(old: FloatArray, new: FloatArray, k: Int, level: Float): Boolean {
            val k2 = (k + 1) % 4
            var sum = 0f
            var bright = 0
            var n = 0
            for (i in 0 until 12) {
                val t = (i + 0.5f) / 12f
                for (j in 0 until 5) {
                    val u = (j + 0.5f) / 5f
                    val ox = old[k * 2] + (old[k2 * 2] - old[k * 2]) * t
                    val oy = old[k * 2 + 1] + (old[k2 * 2 + 1] - old[k * 2 + 1]) * t
                    val nx = new[k * 2] + (new[k2 * 2] - new[k * 2]) * t
                    val ny = new[k * 2 + 1] + (new[k2 * 2 + 1] - new[k * 2 + 1]) * t
                    val v = sample(light, w, h, ox + (nx - ox) * u, oy + (ny - oy) * u)
                    sum += v
                    n++
                    if (v >= 0.6f * level) bright++
                }
            }
            return sum / n >= 0.72f * level && bright >= 0.75f * n
        }
        val poolH = distinct(lines.filter { abs(it.theta - halfPi) <= tilt }, { yAt0(it, w / 2f) }, 0.04f * h, 16)
        val poolV = distinct(lines.filter { it.theta <= tilt || it.theta >= Math.PI.toFloat() - tilt }, { xAt0(it, h / 2f) }, 0.04f * w, 16)
        fun parallel(a: HoughLine, b: HoughLine): Boolean {
            var d = abs(a.theta - b.theta)
            if (d > Math.PI / 2) d = Math.PI.toFloat() - d
            return d <= 0.12f
        }
        // Outward distance (in pixels) of line [l] from side [k] of [cur], or a negative number when it is not outside.
        fun outwardDistance(cur: HoughLine, l: HoughLine, k: Int): Float = when (k) {
            0 -> yAt(cur, w / 2f) - yAt(l, w / 2f)
            2 -> yAt(l, w / 2f) - yAt(cur, w / 2f)
            3 -> xAt(cur, h / 2f) - xAt(l, h / 2f)
            else -> xAt(l, h / 2f) - xAt(cur, h / 2f)
        }
        // A page's inner margin or ruled line can have stronger edges than the soft real edge of the page.
        // If there is another straight edge just outside a side and the strip in between is as bright as
        // the page, the page really continues up to that edge.
        fun extendOutward(start: Array<HoughLine>): Array<HoughLine> {
            var cur = start
            repeat(2) {
                var improved = false
                for (k in 0 until 4) {
                    val curC = cornersOf(cur) ?: return cur
                    val level = paperLevel(light, w, h, curC)
                    val span = if (k % 2 == 0) h else w
                    val pool = if (k % 2 == 0) poolH else poolV
                    val options = pool.filter { parallel(it, cur[k]) }
                        .map { it to outwardDistance(cur[k], it, k) }
                        .filter { it.second >= 0.02f * span && it.second <= 0.22f * span }
                        .sortedBy { it.second }
                    for ((l, dd) in options) {
                        val next = cur.copyOf().also { it[k] = l }
                        val nc = cornersOf(next)
                            if (nc == null) continue
                        if (side(nc, k) < 0.4f) continue
                        if (!stripIsPaper(curC, nc, k, level)) continue
                        cur = next
                        improved = true
                        break
                    }
                }
                if (!improved) return cur
            }
            return cur
        }

        class Combo(val sides: Array<HoughLine>, val candidate: Candidate)
        val combos = ArrayList<Combo>()
        for (i1 in horizontals.indices) for (i2 in i1 + 1 until horizontals.size) {
            val ha = horizontals[i1]; val hb = horizontals[i2]
            val top = if (yAt(ha, w / 2f) <= yAt(hb, w / 2f)) ha else hb
            val bottom = if (top === ha) hb else ha
            if (yAt(bottom, w / 2f) - yAt(top, w / 2f) < 0.18f * h) continue
            for (j1 in verticals.indices) for (j2 in j1 + 1 until verticals.size) {
                val va = verticals[j1]; val vb = verticals[j2]
                val left = if (xAt(va, h / 2f) <= xAt(vb, h / 2f)) va else vb
                val right = if (left === va) vb else va
                if (xAt(right, h / 2f) - xAt(left, h / 2f) < 0.18f * w) continue
                val sides = arrayOf(top, right, bottom, left)
                val c = cornersOf(sides) ?: continue
                val cand = candidateOf(c) ?: continue
                combos += Combo(sides, cand)
            }
        }
        combos.sortByDescending { it.candidate.support * Math.pow(it.candidate.area.toDouble(), 0.35).toFloat() * parallelFactor(it.candidate.quad, w, h) }
        val result = ArrayList<Candidate>()
        for (combo in combos.take(keep)) {
            val extended = extendOutward(combo.sides)
            val ec = if (extended !== combo.sides) cornersOf(extended)?.let { candidateOf(it) } else null
            result += ec ?: combo.candidate
        }
        return result
    }

    /**
     * Guess based on how much fine detail (text, ruled lines, binding) each part of the picture has:
     * the biggest "busy" area is taken as the page when it is clearly busier than the rest.
     */
    private fun byTexture(gray: IntArray, mag: IntArray, w: Int, h: Int): Candidate? {
        val light = boxBlur(gray, w, h, 1)
        val energy = IntArray(w * h)
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val gx = light[i + 1] - light[i - 1]
                val gy = light[i + w] - light[i - w]
                energy[i] = min(abs(gx) + abs(gy), TEXTURE_CAP) * 4
            }
        }
        val busy = boxBlur(boxBlur(energy, w, h, 3), w, h, 3)
        val level = otsuThreshold(IntArray(busy.size) { (busy[it] / 4).coerceIn(0, 255) }) * 4
        val mask = BooleanArray(w * h) { busy[it] > level }
        var inSum = 0L
        var inCount = 0
        var outSum = 0L
        var outCount = 0
        for (i in busy.indices) {
            if (mask[i]) { inSum += busy[i]; inCount++ } else { outSum += busy[i]; outCount++ }
        }
        if (inCount == 0 || outCount == 0) return null
        val inMean = inSum.toFloat() / inCount
        val outMean = outSum.toFloat() / outCount
        if (inMean < TEXTURE_MIN_BUSY || inMean < 1.8f * outMean) return null
        return biggestShape(fillHoles(mask, w, h), mag, w, h, shrink = 0f)
    }

    private const val TEXTURE_CAP = 40
    private const val TEXTURE_MIN_BUSY = 24f


    private fun rescore(old: Candidate, quad: DocQuad, mag: IntArray, w: Int, h: Int): Candidate? {
        val c = FloatArray(8)
        quad.toList().forEachIndexed { i, p ->
            c[i * 2] = p.x * (w - 1)
            c[i * 2 + 1] = p.y * (h - 1)
        }
        if (!isReasonableQuad(c)) return null
        val frameArea = w.toFloat() * h
        val area = (polygonArea(c) / frameArea).coerceAtMost(1f)
        if (area < 0.08f) return null
        val margin = COMPLETE_MARGIN
        val complete = quad.toList().all { it.x in margin..(1f - margin) && it.y in margin..(1f - margin) }
        return Candidate(quad, area * old.solidity, edgeSupport(c, mag, w, h), area, complete, old.solidity, old.fromLines)
    }


    private fun borderMidLevel(img: IntArray, w: Int, h: Int): Int {
        val bx = max(2, w / 16)
        val by = max(2, h / 16)
        val ring = ArrayList<Int>()
        val centre = ArrayList<Int>()
        for (y in 0 until h step 2) {
            for (x in 0 until w step 2) {
                val v = img[y * w + x]
                if (x < bx || x >= w - bx || y < by || y >= h - by) ring += v
                else if (x in (w / 4)..(w * 3 / 4) && y in (h / 4)..(h * 3 / 4)) centre += v
            }
        }
        if (ring.isEmpty() || centre.isEmpty()) return 128
        ring.sort()
        centre.sort()
        val desk = ring[ring.size / 2]
        val paper = centre[(centre.size * 0.85f).toInt().coerceAtMost(centre.size - 1)]
        return (desk + paper) / 2
    }
    private fun percentile(gray: IntArray, pct: Int): Int {
        val hist = IntArray(256)
        for (v in gray) hist[v.coerceIn(0, 255)]++
        val target = gray.size.toLong() * pct / 100
        var acc = 0L
        for (v in 0 until 256) {
            acc += hist[v]
            if (acc >= target) return v
        }
        return 255
    }

    private fun otsuThreshold(gray: IntArray): Int {
        val hist = IntArray(256)
        for (v in gray) hist[v.coerceIn(0, 255)]++
        val total = gray.size
        var sumAll = 0L
        for (v in 0 until 256) sumAll += v.toLong() * hist[v]
        var sumB = 0L
        var wB = 0
        var best = -1.0
        var threshold = 128
        for (t in 0 until 256) {
            wB += hist[t]
            if (wB == 0) continue
            val wF = total - wB
            if (wF == 0) break
            sumB += t.toLong() * hist[t]
            val mB = sumB.toDouble() / wB
            val mF = (sumAll - sumB).toDouble() / wF
            val between = wB.toDouble() * wF * (mB - mF) * (mB - mF)
            if (between > best) {
                best = between
                threshold = t
            }
        }
        return threshold
    }

    /**
     * Snaps a rough outline onto the real paper edges: for each side, the strongest brightness edge
     * across the side is found at many points, a straight line is fitted through them (ignoring
     * outliers) and neighbouring lines are intersected to give the corners. Works on any resolution,
     * so a coarse live guess can be sharpened on the full-size photo. Returns [rough] if the edges
     * are not clear enough to trust.
     */
    fun refine(luma: ByteArray, w: Int, h: Int, rough: DocQuad, trusted: Boolean = false): DocQuad {
        if (w < 32 || h < 32 || luma.size < w * h) return rough
        val gray = IntArray(w * h) { luma[it].toInt() and 0xFF }
        val smooth = boxBlur(gray, w, h, max(1, min(w, h) / 300))
        // A [trusted] outline already sits on the page edge (it came from a detection): only polish it, never
        // push it outwards or search far, or it can latch onto a shadow or the desk edge behind the page.
        if (trusted) {
            val a = refinePass(smooth, w, h, rough, expand = false, rangeFactor = 0.3f)
            return refinePass(smooth, w, h, a, expand = false, rangeFactor = 0.18f)
        }
        // First pass finds the edges from far away, the second one polishes with a narrow search.
        val first = refinePass(smooth, w, h, rough, expand = true, rangeFactor = 1f)
        return refinePass(smooth, w, h, first, expand = false, rangeFactor = 0.4f)
    }

    private fun refinePass(smooth: IntArray, w: Int, h: Int, rough: DocQuad, expand: Boolean, rangeFactor: Float): DocQuad {
        val start = FloatArray(8)
        rough.toList().forEachIndexed { i, p ->
            start[i * 2] = p.x * (w - 1)
            start[i * 2 + 1] = p.y * (h - 1)
        }
        // A guess that hugs the printed text is pushed out to the real edge of the page.
        val c = if (expand) expandOutward(smooth, w, h, start) else start
        val cx = (c[0] + c[2] + c[4] + c[6]) / 4f
        val cy = (c[1] + c[3] + c[5] + c[7]) / 4f
        val range = max(3f, 0.035f * max(w, h) * rangeFactor)
        val step = max(1f, min(w, h) / 300f)
        val base = 3f * step

        // line k: point (px, py) and unit direction (dx, dy)
        val lines = Array(4) { FloatArray(4) }
        val fitted = BooleanArray(4)
        for (k in 0 until 4) {
            val ax = c[k * 2]
            val ay = c[k * 2 + 1]
            val bx = c[((k + 1) % 4) * 2]
            val by = c[((k + 1) % 4) * 2 + 1]
            val len = sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay))
            val dx = (bx - ax) / max(len, 1e-3f)
            val dy = (by - ay) / max(len, 1e-3f)
            lines[k] = floatArrayOf(ax, ay, dx, dy)
            var nx = dy
            var ny = -dx
            if ((ax - cx) * nx + (ay - cy) * ny < 0f) {
                nx = -nx
                ny = -ny
            }
            val samples = 40
            val offsetsCount = (2 * range / step).toInt() + 1
            val profiles = Array(samples) { FloatArray(offsetsCount) }
            val basePts = Array(samples) { FloatArray(2) }
            var positive = 0
            var negative = 0
            for (s in 0 until samples) {
                val t = 0.1f + 0.8f * (s + 0.5f) / samples
                val px = ax + dx * len * t
                val py = ay + dy * len * t
                basePts[s][0] = px
                basePts[s][1] = py
                var peak = 0f
                for (o in 0 until offsetsCount) {
                    val off = -range + o * step
                    val g = sample(smooth, w, h, px + nx * (off + base), py + ny * (off + base)) -
                        sample(smooth, w, h, px + nx * (off - base), py + ny * (off - base))
                    profiles[s][o] = g
                    if (abs(g) > abs(peak)) peak = g
                }
                if (abs(peak) >= MIN_EDGE_STEP) {
                    if (peak > 0f) positive++ else negative++
                }
            }
            if (positive + negative < 12) continue
            val sign = if (positive >= negative) 1f else -1f
            val xs = ArrayList<Float>()
            val ys = ArrayList<Float>()
            for (s in 0 until samples) {
                var bestO = -1
                var bestG = MIN_EDGE_STEP
                for (o in 0 until offsetsCount) {
                    val g = sign * profiles[s][o]
                    if (g > bestG) {
                        bestG = g
                        bestO = o
                    }
                }
                if (bestO < 0) continue
                val off = -range + bestO * step
                xs += basePts[s][0] + nx * off
                ys += basePts[s][1] + ny * off
            }
            val line = fitLine(xs, ys, tolerance = max(1.5f, step * 1.5f), minPoints = max(10, (samples * 0.35f).toInt()))
            if (line != null) {
                // keep the direction pointing the same way as the rough side
                if (line[2] * dx + line[3] * dy < 0f) {
                    line[2] = -line[2]
                    line[3] = -line[3]
                }
                lines[k] = line
                fitted[k] = true
            }
        }
        if (fitted.none { it }) return if (c === start) rough else cornersToQuad(c, w, h)

        val out = FloatArray(8)
        for (k in 0 until 4) {
            // corner k is where side k-1 meets side k
            val prev = lines[(k + 3) % 4]
            val cur = lines[k]
            val p = intersect(prev, cur)
            val okDist = p != null && sqrt((p[0] - c[k * 2]) * (p[0] - c[k * 2]) + (p[1] - c[k * 2 + 1]) * (p[1] - c[k * 2 + 1])) <= range * 2.2f
            if (p != null && okDist) {
                out[k * 2] = p[0]
                out[k * 2 + 1] = p[1]
            } else {
                out[k * 2] = c[k * 2]
                out[k * 2 + 1] = c[k * 2 + 1]
            }
        }
        if (!isReasonableQuad(out)) return if (c === start) rough else cornersToQuad(c, w, h)
        val ratio = polygonArea(out) / max(polygonArea(c), 1f)
        if (ratio < 0.8f || ratio > 1.25f) return if (c === start) rough else cornersToQuad(c, w, h)
        fun n(i: Int) = Corner((out[i] / (w - 1)).coerceIn(0f, 1f), (out[i + 1] / (h - 1)).coerceIn(0f, 1f))
        return DocQuad(n(0), n(2), n(4), n(6))
    }

    /** A corner closer than this to the frame edge (share of the frame) means the page is cut off. */
    private const val COMPLETE_MARGIN = 0.004f
    private const val MIN_EDGE_STEP = 14f
    private fun cornersToQuad(c: FloatArray, w: Int, h: Int): DocQuad {
        fun n(i: Int) = Corner((c[i] / (w - 1)).coerceIn(0f, 1f), (c[i + 1] / (h - 1)).coerceIn(0f, 1f))
        return DocQuad(n(0), n(2), n(4), n(6))
    }

    private const val EXPAND_DROP = 16f
    /**
     * 0..1: how clearly the paper differs from its surroundings along every side, using the brightness
     * averaged along the whole side. A line drawn across the middle of a page scores about zero.
     */
    private fun contrastFactor(img: IntArray, w: Int, h: Int, quad: DocQuad): Float {
        val c = FloatArray(8)
        quad.toList().forEachIndexed { i, p ->
            c[i * 2] = p.x * (w - 1)
            c[i * 2 + 1] = p.y * (h - 1)
        }
        val cx = (c[0] + c[2] + c[4] + c[6]) / 4f
        val cy = (c[1] + c[3] + c[5] + c[7]) / 4f
        val bw = max(3f, 0.03f * min(w, h))
        var weakest = Float.MAX_VALUE
        for (k in 0 until 4) {
            val ax = c[k * 2]
            val ay = c[k * 2 + 1]
            val bx = c[((k + 1) % 4) * 2]
            val by = c[((k + 1) % 4) * 2 + 1]
            val len = sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay))
            if (len < 4f) return 0f
            val dx = (bx - ax) / len
            val dy = (by - ay) / len
            var nx = dy
            var ny = -dx
            if ((ax - cx) * nx + (ay - cy) * ny < 0f) {
                nx = -nx
                ny = -ny
            }
            var inner = 0f
            var outer = 0f
            val samples = 30
            for (i in 0 until samples) {
                val t = 0.1f + 0.8f * (i + 0.5f) / samples
                val px = ax + dx * len * t
                val py = ay + dy * len * t
                inner += (sample(img, w, h, px - nx * bw * 0.5f, py - ny * bw * 0.5f) + sample(img, w, h, px - nx * bw * 1.2f, py - ny * bw * 1.2f)) / 2f
                outer += (sample(img, w, h, px + nx * bw * 0.5f, py + ny * bw * 0.5f) + sample(img, w, h, px + nx * bw * 1.2f, py + ny * bw * 1.2f)) / 2f
            }
            val diff = abs(inner - outer) / samples
            if (diff < weakest) weakest = diff
        }
        return (weakest / 14f).coerceIn(0f, 1f)
    }

    /**
     * 0..1: how much of the inside of the outline is "paper bright". A real page is bright all over (ink and
     * ruled lines are thin); an outline that has swallowed dark cloth, a floor or a hand has big dark parts inside.
     * This is what tells a loose outline from the page when the background is busy and full of edges.
     */
    private fun coverageFactor(img: IntArray, w: Int, h: Int, quad: DocQuad): Float {
        val c = FloatArray(8)
        quad.toList().forEachIndexed { i, p ->
            c[i * 2] = p.x * (w - 1)
            c[i * 2 + 1] = p.y * (h - 1)
        }
        val level = paperLevel(img, w, h, c)
        if (level < 1f) return 0f
        val minX = max(0, min(min(c[0], c[2]), min(c[4], c[6])).toInt())
        val maxX = min(w - 1, max(max(c[0], c[2]), max(c[4], c[6])).toInt())
        val minY = max(0, min(min(c[1], c[3]), min(c[5], c[7])).toInt())
        val maxY = min(h - 1, max(max(c[1], c[3]), max(c[5], c[7])).toInt())
        var total = 0
        var bright = 0
        var y = minY
        while (y <= maxY) {
            var x = minX
            while (x <= maxX) {
                var sign = 0
                var inside = true
                for (k in 0 until 4) {
                    val cross = (c[((k + 1) % 4) * 2] - c[k * 2]) * (y - c[k * 2 + 1]) - (c[((k + 1) % 4) * 2 + 1] - c[k * 2 + 1]) * (x - c[k * 2])
                    val s = if (cross > 0) 1 else if (cross < 0) -1 else 0
                    if (s != 0) {
                        if (sign == 0) sign = s else if (sign != s) { inside = false; break }
                    }
                }
                if (inside) {
                    total++
                    if (img[y * w + x] >= COVERAGE_LEVEL * level) bright++
                }
                x++
            }
            y++
        }
        if (total == 0) return 0f
        return ((bright.toFloat() / total - COVERAGE_FLOOR) / (1f - COVERAGE_FLOOR - 0.04f)).coerceIn(0f, 1f)
    }

    private const val COVERAGE_LEVEL = 0.5f
    private const val COVERAGE_FLOOR = 0.7f

    /** Brightness that most of the paper inside [c] has (75th percentile). */
    private fun paperLevel(img: IntArray, w: Int, h: Int, c: FloatArray): Float {
        val minX = max(0, min(min(c[0], c[2]), min(c[4], c[6])).toInt())
        val maxX = min(w - 1, max(max(c[0], c[2]), max(c[4], c[6])).toInt())
        val minY = max(0, min(min(c[1], c[3]), min(c[5], c[7])).toInt())
        val maxY = min(h - 1, max(max(c[1], c[3]), max(c[5], c[7])).toInt())
        val hist = IntArray(256)
        var n = 0
        var sign = 0
        val stride = max(1, (maxX - minX) / 80)
        var y = minY
        while (y <= maxY) {
            var x = minX
            while (x <= maxX) {
                var inside = true
                sign = 0
                for (k in 0 until 4) {
                    val x1 = c[k * 2]
                    val y1 = c[k * 2 + 1]
                    val x2 = c[((k + 1) % 4) * 2]
                    val y2 = c[((k + 1) % 4) * 2 + 1]
                    val cross = (x2 - x1) * (y - y1) - (y2 - y1) * (x - x1)
                    val s = if (cross > 0) 1 else if (cross < 0) -1 else 0
                    if (s != 0) {
                        if (sign == 0) sign = s else if (sign != s) { inside = false; break }
                    }
                }
                if (inside) {
                    hist[img[y * w + x].coerceIn(0, 255)]++
                    n++
                }
                x += stride
            }
            y += stride
        }
        if (n == 0) return 255f
        var acc = 0
        for (v in 0 until 256) {
            acc += hist[v]
            if (acc >= n * 0.75f) return v.toFloat()
        }
        return 255f
    }

    /**
     * For each side: if the page's real edge is a bit further out (a bright margin followed by a drop
     * to the desk, seen in the brightness averaged along the whole side), move the side there.
     */
    private fun expandOutward(img: IntArray, w: Int, h: Int, c: FloatArray): FloatArray {
        val level = paperLevel(img, w, h, c)
        val cx = (c[0] + c[2] + c[4] + c[6]) / 4f
        val cy = (c[1] + c[3] + c[5] + c[7]) / 4f
        val minDim = min(w, h).toFloat()
        val stp = max(1f, minDim / 220f)
        val s = 2f * stp
        val maxOut = 0.22f * minDim
        val lines = Array(4) { FloatArray(4) }
        var moved = false
        for (k in 0 until 4) {
            val ax = c[k * 2]
            val ay = c[k * 2 + 1]
            val bx = c[((k + 1) % 4) * 2]
            val by = c[((k + 1) % 4) * 2 + 1]
            val len = sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay))
            val dx = (bx - ax) / max(len, 1e-3f)
            val dy = (by - ay) / max(len, 1e-3f)
            var nx = dy
            var ny = -dx
            if ((ax - cx) * nx + (ay - cy) * ny < 0f) {
                nx = -nx
                ny = -ny
            }
            fun profile(o: Float): Float {
                var sum = 0f
                val samples = 30
                for (i in 0 until samples) {
                    val t = 0.15f + 0.7f * (i + 0.5f) / samples
                    sum += sample(img, w, h, ax + dx * len * t + nx * o, ay + dy * len * t + ny * o)
                }
                return sum / samples
            }
            // Mean brightness of a band of paper-width [bw] ending at offset [o] (inner) or starting at it (outer).
            val bw = max(2f * stp, 0.03f * minDim)
            fun band(from: Float, to: Float): Float {
                var sum = 0f
                var n = 0
                var p = from
                while (p <= to) {
                    sum += profile(p)
                    n++
                    p += stp
                }
                return if (n == 0) 0f else sum / n
            }
            fun drop(o: Float): Float {
                val inner = band(o - bw, o)
                if (inner < level * 0.75f) return -999f // the margin must be as bright as the paper
                return inner - band(o + s, o + s + bw)
            }
            // Drop in brightness across every possible edge position; the real page edge is the biggest, nearest one.
            val start0 = -0.02f * minDim
            val count = ((maxOut - start0) / stp).toInt() + 1
            val drops = FloatArray(count) { drop(start0 + it * stp) }
            val maxDrop = drops.maxOrNull() ?: 0f
            var shift = 0f
            if (maxDrop >= EXPAND_DROP) {
                val need = max(EXPAND_DROP, 0.7f * maxDrop)
                for (i in 1 until count - 1) {
                    if (drops[i] >= need && drops[i] >= drops[i - 1] && drops[i] >= drops[i + 1]) {
                        shift = max(0f, start0 + i * stp)
                        break
                    }
                }
            }
            if (shift > 0f) moved = true
            lines[k] = floatArrayOf(ax + nx * shift, ay + ny * shift, dx, dy)
        }
        if (!moved) return c
        val out = FloatArray(8)
        for (k in 0 until 4) {
            val p = intersect(lines[(k + 3) % 4], lines[k]) ?: return c
            out[k * 2] = p[0]
            out[k * 2 + 1] = p[1]
        }
        if (!isReasonableQuad(out)) return c
        val ratio = polygonArea(out) / max(polygonArea(c), 1f)
        return if (ratio in 1f..2.6f) out else c
    }

    private fun sample(img: IntArray, w: Int, h: Int, x: Float, y: Float): Float {
        val xc = x.coerceIn(0f, (w - 1).toFloat())
        val yc = y.coerceIn(0f, (h - 1).toFloat())
        val x0 = xc.toInt()
        val y0 = yc.toInt()
        val x1 = min(x0 + 1, w - 1)
        val y1 = min(y0 + 1, h - 1)
        val fx = xc - x0
        val fy = yc - y0
        val top = img[y0 * w + x0] * (1f - fx) + img[y0 * w + x1] * fx
        val bottom = img[y1 * w + x0] * (1f - fx) + img[y1 * w + x1] * fx
        return top * (1f - fy) + bottom * fy
    }

    /** Total-least-squares line through the points, repeatedly dropping outliers. Returns px, py, dx, dy. */
    private fun fitLine(xs: List<Float>, ys: List<Float>, tolerance: Float, minPoints: Int): FloatArray? {
        var idx = xs.indices.toList()
        if (idx.size < minPoints) return null
        var result: FloatArray? = null
        repeat(5) {
            if (idx.size < minPoints) return null
            var mx = 0f
            var my = 0f
            for (i in idx) { mx += xs[i]; my += ys[i] }
            mx /= idx.size
            my /= idx.size
            var sxx = 0f
            var syy = 0f
            var sxy = 0f
            for (i in idx) {
                val dx = xs[i] - mx
                val dy = ys[i] - my
                sxx += dx * dx
                syy += dy * dy
                sxy += dx * dy
            }
            val theta = 0.5f * atan2(2f * sxy, sxx - syy)
            val dirX = cos(theta)
            val dirY = sin(theta)
            result = floatArrayOf(mx, my, dirX, dirY)
            // distance of every point (also the dropped ones) from this line
            val keep = xs.indices.filter { i -> abs((xs[i] - mx) * dirY - (ys[i] - my) * dirX) <= tolerance }
            if (keep.size == idx.size) return result
            idx = keep
        }
        return if (idx.size >= minPoints) result else null
    }

    private fun intersect(a: FloatArray, b: FloatArray): FloatArray? {
        val cross = a[2] * b[3] - a[3] * b[2]
        if (abs(cross) < 0.15f) return null // nearly parallel
        val t = ((b[0] - a[0]) * b[3] - (b[1] - a[1]) * b[2]) / cross
        return floatArrayOf(a[0] + a[2] * t, a[1] + a[3] * t)
    }
    private fun gradient(gray: IntArray, w: Int, h: Int): IntArray {
        val mag = IntArray(w * h)
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val i = y * w + x
                val gx = -gray[i - w - 1] - 2 * gray[i - 1] - gray[i + w - 1] +
                    gray[i - w + 1] + 2 * gray[i + 1] + gray[i + w + 1]
                val gy = -gray[i - w - 1] - 2 * gray[i - w] - gray[i - w + 1] +
                    gray[i + w - 1] + 2 * gray[i + w] + gray[i + w + 1]
                mag[i] = min(abs(gx) + abs(gy), 2047)
            }
        }
        return mag
    }

    /** Share of the outline (0..1) that lies on a real brightness edge. */
    private fun edgeSupport(c: FloatArray, mag: IntArray, w: Int, h: Int): Float {
        var hit = 0
        var total = 0
        for (k in 0 until 4) {
            val x1 = c[k * 2]
            val y1 = c[k * 2 + 1]
            val x2 = c[((k + 1) % 4) * 2]
            val y2 = c[((k + 1) % 4) * 2 + 1]
            val len = sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1))
            val samples = max(8, (len / 2f).toInt())
            for (s in 0 until samples) {
                val t = (s + 0.5f) / samples
                val px = (x1 + (x2 - x1) * t).toInt().coerceIn(0, w - 1)
                val py = (y1 + (y2 - y1) * t).toInt().coerceIn(0, h - 1)
                var strongest = 0
                for (dy in -3..3) {
                    val yy = py + dy
                    if (yy < 0 || yy >= h) continue
                    for (dx in -3..3) {
                        val xx = px + dx
                        if (xx < 0 || xx >= w) continue
                        val m = mag[yy * w + xx]
                        if (m > strongest) strongest = m
                    }
                }
                total++
                if (strongest >= EDGE_STRENGTH) hit++
            }
        }
        return if (total == 0) 0f else hit.toFloat() / total
    }

    private const val EDGE_STRENGTH = 70

    private fun byEdges(gray: IntArray, mag: IntArray, w: Int, h: Int, percentile: Double): Candidate? {
        val hist = IntArray(2048)
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) hist[mag[y * w + x]]++
        }
        // Edge threshold: 88th percentile of the gradient, never below a noise floor.
        val total = (w - 2) * (h - 2)
        var acc = 0
        var threshold = 2047
        for (v in 0 until 2048) {
            acc += hist[v]
            if (acc >= total * percentile) {
                threshold = v
                break
            }
        }
        threshold = max(threshold, 40)

        val edge = BooleanArray(w * h) { mag[it] >= threshold }
        val closed = dilate(edge, w, h)

        // Flood the background from every non-edge pixel on the frame border.
        val outside = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0
        fun seed(i: Int) {
            if (!closed[i] && !outside[i]) {
                outside[i] = true
                queue[tail++] = i
            }
        }
        for (x in 0 until w) {
            seed(x)
            seed((h - 1) * w + x)
        }
        for (y in 0 until h) {
            seed(y * w)
            seed(y * w + w - 1)
        }
        while (head < tail) {
            val i = queue[head++]
            val x = i % w
            val y = i / w
            if (x > 0) seed(i - 1)
            if (x < w - 1) seed(i + 1)
            if (y > 0) seed(i - w)
            if (y < h - 1) seed(i + w)
        }
        val inside = BooleanArray(w * h) { !outside[it] }
        // The closed outline is 1-2 px thicker than the real edge, so pull the corners in a little.
        return biggestShape(inside, mag, w, h, shrink = 1.5f * w / 200f)
    }

    private fun byBrightness(gray: IntArray, mag: IntArray, w: Int, h: Int, threshold: Int): Candidate? {
        val bright = BooleanArray(w * h) { gray[it] > threshold }
        val candidate = biggestShape(fillHoles(bright, w, h), mag, w, h, shrink = 0f) ?: return null

        // The paper must be clearly brighter than what surrounds it.
        var inSum = 0L
        var inCount = 0
        var outSum = 0L
        var outCount = 0
        for (i in gray.indices) {
            if (bright[i]) {
                inSum += gray[i]; inCount++
            } else {
                outSum += gray[i]; outCount++
            }
        }
        if (inCount == 0 || outCount == 0) return null
        val contrast = inSum.toFloat() / inCount - outSum.toFloat() / outCount
        return if (contrast >= 20f) candidate else null
    }


    /** Turns every area that is completely enclosed by [mask] (text on a page, for example) into part of it. */
    private fun fillHoles(mask: BooleanArray, w: Int, h: Int): BooleanArray {
        val outside = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0
        fun seed(i: Int) {
            if (!mask[i] && !outside[i]) {
                outside[i] = true
                queue[tail++] = i
            }
        }
        for (x in 0 until w) {
            seed(x)
            seed((h - 1) * w + x)
        }
        for (y in 0 until h) {
            seed(y * w)
            seed(y * w + w - 1)
        }
        while (head < tail) {
            val i = queue[head++]
            val x = i % w
            val y = i / w
            if (x > 0) seed(i - 1)
            if (x < w - 1) seed(i + 1)
            if (y > 0) seed(i - w)
            if (y < h - 1) seed(i + w)
        }
        return BooleanArray(w * h) { !outside[it] }
    }
    /** Largest 4-connected blob of true pixels, reduced to a validated quadrilateral. */
    private fun biggestShape(mask: BooleanArray, mag: IntArray, w: Int, h: Int, shrink: Float): Candidate? {
        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var bestCount = 0
        var bestCorners: FloatArray? = null

        for (start in mask.indices) {
            if (!mask[start] || visited[start]) continue
            var head = 0
            var tail = 0
            queue[tail++] = start
            visited[start] = true
            var minSum = Int.MAX_VALUE
            var maxSum = Int.MIN_VALUE
            var minDiff = Int.MAX_VALUE
            var maxDiff = Int.MIN_VALUE
            var tlI = 0
            var brI = 0
            var trI = 0
            var blI = 0
            while (head < tail) {
                val i = queue[head++]
                val x = i % w
                val y = i / w
                val s = x + y
                val d = x - y
                if (s < minSum) { minSum = s; tlI = i }
                if (s > maxSum) { maxSum = s; brI = i }
                if (d > maxDiff) { maxDiff = d; trI = i }
                if (d < minDiff) { minDiff = d; blI = i }
                if (x > 0 && mask[i - 1] && !visited[i - 1]) { visited[i - 1] = true; queue[tail++] = i - 1 }
                if (x < w - 1 && mask[i + 1] && !visited[i + 1]) { visited[i + 1] = true; queue[tail++] = i + 1 }
                if (y > 0 && mask[i - w] && !visited[i - w]) { visited[i - w] = true; queue[tail++] = i - w }
                if (y < h - 1 && mask[i + w] && !visited[i + w]) { visited[i + w] = true; queue[tail++] = i + w }
            }
            if (tail > bestCount) {
                bestCount = tail
                bestCorners = floatArrayOf(
                    (tlI % w).toFloat(), (tlI / w).toFloat(),
                    (trI % w).toFloat(), (trI / w).toFloat(),
                    (brI % w).toFloat(), (brI / w).toFloat(),
                    (blI % w).toFloat(), (blI / w).toFloat()
                )
            }
        }

        val c = bestCorners ?: return null
        val frameArea = w.toFloat() * h
        if (bestCount < frameArea * 0.10f || bestCount > frameArea * 0.97f) return null

        // Pull corners towards the centre of the shape by [shrink] pixels.
        val cx = (c[0] + c[2] + c[4] + c[6]) / 4f
        val cy = (c[1] + c[3] + c[5] + c[7]) / 4f
        if (shrink > 0f) {
            for (k in 0 until 4) {
                val dx = cx - c[k * 2]
                val dy = cy - c[k * 2 + 1]
                val len = sqrt(dx * dx + dy * dy)
                if (len > shrink) {
                    c[k * 2] += dx / len * shrink
                    c[k * 2 + 1] += dy / len * shrink
                }
            }
        }

        val quadArea = polygonArea(c)
        if (quadArea < frameArea * 0.08f) return null
        // A real sheet fills most of its bounding quadrilateral.
        val solidity = bestCount / quadArea
        if (solidity < 0.72f) return null
        if (!isReasonableQuad(c)) return null

        fun n(xIdx: Int) = Corner(
            (c[xIdx] / (w - 1)).coerceIn(0f, 1f),
            (c[xIdx + 1] / (h - 1)).coerceIn(0f, 1f)
        )
        val quad = DocQuad(n(0), n(2), n(4), n(6))
        val areaFraction = (quadArea / frameArea).coerceAtMost(1f)
        val score = areaFraction * min(solidity, 1f)
        val support = edgeSupport(c, mag, w, h)
        val margin = COMPLETE_MARGIN
        val complete = quad.toList().all { it.x in margin..(1f - margin) && it.y in margin..(1f - margin) }
        return Candidate(quad, score, support, areaFraction, complete, min(solidity, 1f))
    }

    private fun polygonArea(c: FloatArray): Float {
        var sum = 0f
        for (k in 0 until 4) {
            val x1 = c[k * 2]
            val y1 = c[k * 2 + 1]
            val x2 = c[((k + 1) % 4) * 2]
            val y2 = c[((k + 1) % 4) * 2 + 1]
            sum += x1 * y2 - x2 * y1
        }
        return abs(sum) / 2f
    }

    /** Convex, with every corner between roughly 55 and 125 degrees. */
    private fun isReasonableQuad(c: FloatArray): Boolean {
        var sign = 0
        for (k in 0 until 4) {
            val ax = c[k * 2]
            val ay = c[k * 2 + 1]
            val bx = c[((k + 1) % 4) * 2]
            val by = c[((k + 1) % 4) * 2 + 1]
            val cx = c[((k + 2) % 4) * 2]
            val cy = c[((k + 2) % 4) * 2 + 1]
            val v1x = ax - bx
            val v1y = ay - by
            val v2x = cx - bx
            val v2y = cy - by
            val l1 = sqrt(v1x * v1x + v1y * v1y)
            val l2 = sqrt(v2x * v2x + v2y * v2y)
            if (l1 < 4f || l2 < 4f) return false
            val cross = v1x * v2y - v1y * v2x
            val s = if (cross > 0) 1 else -1
            if (sign == 0) sign = s else if (sign != s) return false
            val cos = (v1x * v2x + v1y * v2y) / (l1 * l2)
            if (abs(cos) > 0.58f) return false
        }
        return true
    }

    private fun dilate(src: BooleanArray, w: Int, h: Int): BooleanArray {
        val tmp = BooleanArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                tmp[i] = src[i] || (x > 0 && src[i - 1]) || (x < w - 1 && src[i + 1])
            }
        }
        val out = BooleanArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                out[i] = tmp[i] || (y > 0 && tmp[i - w]) || (y < h - 1 && tmp[i + w])
            }
        }
        return out
    }

    internal fun boxBlur(src: IntArray, w: Int, h: Int, radius: Int): IntArray {
        val tmp = IntArray(w * h)
        val out = IntArray(w * h)
        for (y in 0 until h) {
            var sum = 0
            var count = 0
            for (x in 0..min(radius, w - 1)) {
                sum += src[y * w + x]; count++
            }
            for (x in 0 until w) {
                tmp[y * w + x] = sum / count
                val add = x + radius + 1
                val remove = x - radius
                if (add < w) { sum += src[y * w + add]; count++ }
                if (remove >= 0) { sum -= src[y * w + remove]; count-- }
            }
        }
        for (x in 0 until w) {
            var sum = 0
            var count = 0
            for (y in 0..min(radius, h - 1)) {
                sum += tmp[y * w + x]; count++
            }
            for (y in 0 until h) {
                out[y * w + x] = sum / count
                val add = y + radius + 1
                val remove = y - radius
                if (add < h) { sum += tmp[add * w + x]; count++ }
                if (remove >= 0) { sum -= tmp[remove * w + x]; count-- }
            }
        }
        return out
    }
}
