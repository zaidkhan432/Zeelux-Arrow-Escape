package com.example.arrowescape.engine

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Pure geometry, winding-path raycast collision detection, exact segment hit testing,
 * continuous snake path sampling, and independent forward-peeling solvability validation.
 */
object SnakePhysics {

    fun buildOccupancy(arrows: Collection<WindingArrow>, cols: Int, rows: Int): IntArray {
        val occ = IntArray(cols * rows) { -1 }
        for (a in arrows) {
            for (p in a.cells) {
                if (p.x in 0 until cols && p.y in 0 until rows) {
                    occ[p.y * cols + p.x] = a.id
                }
            }
        }
        return occ
    }

    /**
     * Checks whether [arrow]'s complete escape ray starting immediately ahead of [arrow.head]
     * in direction [arrow.dir] is completely free of ANY cell (tail, body, or head) of any arrow.
     */
    fun checkEscape(arrow: WindingArrow, occupancy: IntArray, cols: Int, rows: Int): EscapeCheckResult {
        var cx = arrow.head.x + arrow.dir.dx
        var cy = arrow.head.y + arrow.dir.dy
        var steps = 0

        while (cx in 0 until cols && cy in 0 until rows) {
            val occId = occupancy[cy * cols + cx]
            if (occId != -1) {
                return EscapeCheckResult.Blocked(
                    blockerArrowId = occId,
                    hitCell = GridPt(cx, cy),
                    freeGapCells = steps,
                )
            }
            steps++
            cx += arrow.dir.dx
            cy += arrow.dir.dy
        }
        return EscapeCheckResult.Clear(rayCellsToEdge = steps)
    }

    fun findClearArrows(
        arrows: Collection<WindingArrow>,
        occupancy: IntArray,
        cols: Int,
        rows: Int,
    ): List<WindingArrow> = arrows.filter { checkEscape(it, occupancy, cols, rows) is EscapeCheckResult.Clear }

    /**
     * Independently verifies every invariant of a winding-arrow board:
     * - No empty/stub arrows (length >= 2)
     * - Contiguous orthogonal paths inside board & mask
     * - Escape direction matches final segment (head - neck)
     * - Zero self-overlap or cross-arrow overlap
     * - Complete solvability via forward peeling (every arrow escapes cleanly)
     */
    fun validateLevel(
        arrows: List<WindingArrow>,
        cols: Int,
        rows: Int,
        maskCells: Set<GridPt>? = null,
    ): ValidationReport {
        if (arrows.isEmpty()) return ValidationReport(false, "No arrows generated")

        val occ = IntArray(cols * rows) { -1 }
        val byId = HashMap<Int, WindingArrow>(arrows.size)
        var totalTurns = 0
        var totalLen = 0

        for (a in arrows) {
            if (a.cells.size < 2) {
                return ValidationReport(false, "Arrow ${a.id} has fewer than 2 cells")
            }
            if (byId.containsKey(a.id)) {
                return ValidationReport(false, "Duplicate arrow id ${a.id}")
            }
            val expectedDir = EscapeDir.between(a.cells[a.cells.lastIndex - 1], a.cells.last())
            if (expectedDir != a.dir) {
                return ValidationReport(false, "Arrow ${a.id} dir ${a.dir} != head segment $expectedDir")
            }
            for (i in a.cells.indices) {
                val p = a.cells[i]
                if (p.x !in 0 until cols || p.y !in 0 until rows) {
                    return ValidationReport(false, "Arrow ${a.id} cell $p out of bounds")
                }
                if (maskCells != null && p !in maskCells) {
                    return ValidationReport(false, "Arrow ${a.id} cell $p outside silhouette mask")
                }
                if (i > 0 && EscapeDir.between(a.cells[i - 1], p) == null) {
                    return ValidationReport(false, "Arrow ${a.id} has non-adjacent segment ${a.cells[i - 1]} -> $p")
                }
                val idx = p.y * cols + p.x
                if (occ[idx] != -1) {
                    val reason = if (occ[idx] == a.id) "self-overlap" else "overlap with arrow ${occ[idx]}"
                    return ValidationReport(false, "Arrow ${a.id} $reason at $p")
                }
                occ[idx] = a.id
            }
            byId[a.id] = a
            totalTurns += a.turnCount
            totalLen += a.cells.size
        }

        val remaining = byId.keys.toMutableSet()
        val solutionOrder = ArrayList<Int>(arrows.size)
        var initialOpen = -1
        var waves = 0

        while (remaining.isNotEmpty()) {
            val wave = ArrayList<Int>()
            for (id in remaining) {
                val a = byId.getValue(id)
                if (checkEscape(a, occ, cols, rows) is EscapeCheckResult.Clear) {
                    wave.add(id)
                }
            }
            if (wave.isEmpty()) {
                return ValidationReport(
                    solvable = false,
                    reason = "Deadlock cycle with ${remaining.size} arrows remaining",
                )
            }
            if (initialOpen == -1) initialOpen = wave.size
            waves++
            for (id in wave) {
                remaining.remove(id)
                solutionOrder.add(id)
                for (p in byId.getValue(id).cells) {
                    occ[p.y * cols + p.x] = -1
                }
            }
        }

        return ValidationReport(
            solvable = true,
            solutionOrder = solutionOrder,
            initialOpenCount = initialOpen.coerceAtLeast(1),
            dependencyWaves = waves,
            totalTurns = totalTurns,
            avgLength = totalLen.toFloat() / arrows.size,
        )
    }

    /**
     * Exact polyline hit test in continuous grid coordinates (`x` in `[0, cols]`, `y` in `[0, rows]`).
     * Picks the arrow whose line segments (or arrowhead tip) are closest to `(tapGx, tapGy)`.
     * Returns null if nothing is within [maxDistCells], preventing accidental misfires.
     */
    fun findTappedArrow(
        tapGx: Float,
        tapGy: Float,
        arrows: List<WindingArrow>,
        animStates: Map<Int, ArrowAnimState>,
        maxDistCells: Float = 0.48f,
    ): WindingArrow? {
        var bestArrow: WindingArrow? = null
        var bestDist = maxDistCells

        for (a in arrows) {
            val status = animStates[a.id]?.status ?: continue
            if (status == ArrowStatus.ESCAPED || status == ArrowStatus.EXITING) continue

            var minD = Float.MAX_VALUE
            for (i in 0 until a.cells.lastIndex) {
                val p0 = a.cells[i]
                val p1 = a.cells[i + 1]
                val d = distToSegment(
                    tapGx, tapGy,
                    p0.x + 0.5f, p0.y + 0.5f,
                    p1.x + 0.5f, p1.y + 0.5f,
                )
                if (d < minD) minD = d
            }
            // Also give the arrowhead tip a slightly generous touch area
            val headD = hypot(tapGx - (a.head.x + 0.5f), tapGy - (a.head.y + 0.5f)) * 0.88f
            if (headD < minD) minD = headD

            if (minD < bestDist) {
                bestDist = minD
                bestArrow = a
            }
        }
        return bestArrow
    }

    private fun distToSegment(
        px: Float, py: Float,
        ax: Float, ay: Float,
        bx: Float, by: Float,
    ): Float {
        val abx = bx - ax
        val aby = by - ay
        val lenSq = abx * abx + aby * aby
        if (lenSq < 1e-6f) return hypot(px - ax, py - ay)
        val t = (((px - ax) * abx + (py - ay) * aby) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (ax + t * abx), py - (ay + t * aby))
    }

    /**
     * Samples the moving continuous snake polyline along the arrow's exact winding route
     * plus its straight exit extension off the board!
     *
     * When [travelCells] == 0, returns the resting arrow polyline `[tail -> ... -> head]`.
     * As [travelCells] increases, the head travels straight along [arrow.dir] while the body
     * snakes forward through every horizontal and vertical bend, maintaining constant arc length
     * equal to `(cells.size - 1)` until exiting the board!
     */
    fun sampleSnakePolyline(
        arrow: WindingArrow,
        travelCells: Float,
        exitExtensionCells: Float,
    ): List<PtF> {
        val baseLen = (arrow.cells.size - 1).toFloat()
        if (baseLen <= 0f) return emptyList()

        // Full guide polyline: [tail, ..., neck, head, head + exitExtension * dir]
        val fullPts = ArrayList<PtF>(arrow.cells.size + 1)
        for (p in arrow.cells) {
            fullPts.add(PtF(p.x + 0.5f, p.y + 0.5f))
        }
        val safeExt = max(exitExtensionCells, travelCells + 1f)
        fullPts.add(
            PtF(
                arrow.head.x + 0.5f + arrow.dir.dx * safeExt,
                arrow.head.y + 0.5f + arrow.dir.dy * safeExt,
            )
        )

        val headS = (baseLen + travelCells).coerceIn(0f, baseLen + safeExt)
        val tailS = max(0f, headS - baseLen)
        if (headS - tailS <= 0.01f) return emptyList()

        // Cumulative arc lengths along fullPts (each original segment is length 1f)
        val cumLen = FloatArray(fullPts.size)
        for (i in 1 until fullPts.size) {
            cumLen[i] = cumLen[i - 1] + hypot(
                fullPts[i].x - fullPts[i - 1].x,
                fullPts[i].y - fullPts[i - 1].y,
            )
        }

        val out = ArrayList<PtF>(fullPts.size + 2)
        out.add(evalAtS(fullPts, cumLen, tailS))
        for (i in 1 until fullPts.lastIndex) {
            val s = cumLen[i]
            if (s > tailS + 1e-4f && s < headS - 1e-4f) {
                out.add(fullPts[i])
            }
        }
        out.add(evalAtS(fullPts, cumLen, headS))
        return out
    }

    private fun evalAtS(pts: List<PtF>, cumLen: FloatArray, s: Float): PtF {
        if (s <= 0f) return pts.first()
        val last = pts.lastIndex
        if (s >= cumLen[last]) return pts[last]
        for (i in 1..last) {
            if (s <= cumLen[i]) {
                val segLen = (cumLen[i] - cumLen[i - 1]).coerceAtLeast(1e-5f)
                val t = ((s - cumLen[i - 1]) / segLen).coerceIn(0f, 1f)
                return PtF(
                    pts[i - 1].x + (pts[i].x - pts[i - 1].x) * t,
                    pts[i - 1].y + (pts[i].y - pts[i - 1].y) * t,
                )
            }
        }
        return pts[last]
    }

    /** Computes the ideal total travel distance so the arrow's tail clears the board edge cleanly. */
    fun computeExitTravelCells(arrow: WindingArrow, cols: Int, rows: Int): Float {
        val bodyLen = (arrow.cells.size - 1).toFloat()
        val rayToEdge = when (arrow.dir) {
            EscapeDir.UP -> arrow.head.y + 1
            EscapeDir.DOWN -> rows - arrow.head.y
            EscapeDir.LEFT -> arrow.head.x + 1
            EscapeDir.RIGHT -> cols - arrow.head.x
        }
        return bodyLen + rayToEdge + 1.8f
    }

    /** Picks a clear arrow to highlight as a gentle hint, preferring arrows that unblock others. */
    fun pickHintArrow(arrows: Collection<WindingArrow>, occupancy: IntArray, cols: Int, rows: Int): WindingArrow? {
        val clear = findClearArrows(arrows, occupancy, cols, rows)
        if (clear.isEmpty()) return null
        var best = clear.first()
        var bestScore = -1
        for (candidate in clear) {
            var unlocked = 0
            for (other in arrows) {
                if (other.id == candidate.id) continue
                val res = checkEscape(other, occupancy, cols, rows)
                if (res is EscapeCheckResult.Blocked && res.blockerArrowId == candidate.id) unlocked++
            }
            val score = unlocked * 10 + candidate.lengthCells
            if (score > bestScore) {
                bestScore = score
                best = candidate
            }
        }
        return best
    }

    /**
     * Simplifies a continuous polyline slightly for clean quadratic-corner rendering without overshoot.
     */
    fun hasCornerAt(prev: PtF, cur: PtF, next: PtF): Boolean {
        val dx1 = cur.x - prev.x
        val dy1 = cur.y - prev.y
        val dx2 = next.x - cur.x
        val dy2 = next.y - cur.y
        val cross = dx1 * dy2 - dy1 * dx2
        return kotlin.math.abs(cross) > 1e-3f
    }

    /** Returns safe corner radius for drawing a smooth bend at [cur]. */
    fun cornerTrim(prev: PtF, cur: PtF, next: PtF, desired: Float): Float {
        val l1 = hypot(cur.x - prev.x, cur.y - prev.y)
        val l2 = hypot(next.x - cur.x, next.y - cur.y)
        return min(desired, min(l1, l2) * 0.45f)
    }
}
