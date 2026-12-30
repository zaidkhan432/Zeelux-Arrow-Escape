package com.example.arrowescape.engine

import java.util.Random
import kotlin.math.abs

/**
 * High-performance deterministic generator for 500 unique, solvable winding-arrow puzzles
 * across 18 board shapes and 10 arrow archetypes (very short, short, medium, long, extra-long,
 * snake, U-shape, S-shape, zigzag, spiral).
 *
 * Uses zero-allocation stamped incremental DAG acyclicity checks + independent full-peel validation
 * so even 250-arrow boards (up to 32x38) generate smoothly on mobile.
 */
object SnakeGenerator {

    fun buildMask(silhouette: BoardSilhouette, cols: Int, rows: Int): Set<GridPt> {
        val out = LinkedHashSet<GridPt>(cols * rows)
        val cx = (cols - 1) / 2.0
        val cy = (rows - 1) / 2.0
        for (y in 0 until rows) {
            for (x in 0 until cols) {
                val nx = if (cols > 1) (x - cx) / (cols / 2.0) else 0.0
                val ny = if (rows > 1) (y - cy) / (rows / 2.0) else 0.0
                val inside = when (silhouette) {
                    BoardSilhouette.SQUARE,
                    BoardSilhouette.WIDE_RECT,
                    BoardSilhouette.TALL_VERTICAL,
                    BoardSilhouette.HORIZONTAL_BAND -> true
                    BoardSilhouette.CIRCLE -> nx * nx + ny * ny <= 1.06
                    BoardSilhouette.DIAMOND -> abs(nx) + abs(ny) <= 1.24
                    BoardSilhouette.OCTAGON -> abs(nx) * 0.70 + abs(ny) <= 1.32
                    BoardSilhouette.CROSS -> abs(nx) <= 0.56 || abs(ny) <= 0.56
                    BoardSilhouette.FRAME_HOLE -> !(abs(nx) < 0.24 && abs(ny) < 0.22)
                    BoardSilhouette.HOURGLASS -> abs(nx) <= (0.50 + 0.58 * abs(ny))
                    BoardSilhouette.ARCH_GATE -> !(y >= (rows * 3) / 5 && abs(nx) < 0.30)
                    BoardSilhouette.CROWN -> {
                        ny > 0.06 ||
                            (nx < -0.32 && ny > -0.84 + abs(nx + 0.70) * 1.2) ||
                            (abs(nx) <= 0.36 && ny > -0.94 + abs(nx) * 1.2) ||
                            (nx > 0.32 && ny > -0.84 + abs(nx - 0.70) * 1.2)
                    }
                    BoardSilhouette.KNIGHT_PEDESTAL -> {
                        val pedestal = ny > 0.56
                        val gap = ny in 0.44..0.56
                        val body = ny in 0.04..0.44 && nx in -0.82..0.78
                        val snout = ny in -0.56..-0.12 && nx in -0.84..0.06
                        val neck = ny in -0.90..0.08 && nx in -0.26..0.82
                        val crest = ny in -0.98..-0.68 && nx in -0.06..0.48
                        !gap && (pedestal || body || snout || neck || crest)
                    }
                    BoardSilhouette.STAR_CLUSTER -> {
                        (abs(nx) + abs(ny) <= 1.26) || (abs(nx) <= 0.42 && abs(ny) <= 1.02) || (abs(ny) <= 0.42 && abs(nx) <= 1.02)
                    }
                    BoardSilhouette.TWIN_HALL -> !(cols >= 12 && x in (cols / 2 - 1)..(cols / 2) && y in 3 until (rows - 3))
                    BoardSilhouette.BASTION -> {
                        val cut = maxOf(1, minOf(cols, rows) / 7)
                        !((x + y < cut) || ((cols - 1 - x) + y < cut) || (x + (rows - 1 - y) < cut) || ((cols - 1 - x) + (rows - 1 - y) < cut))
                    }
                    BoardSilhouette.LABYRINTH -> {
                        val c1 = ny in -0.34..-0.24 && nx in -0.58..0.24
                        val c2 = ny in 0.24..0.34 && nx in -0.24..0.58
                        !(c1 || c2)
                    }
                    BoardSilhouette.IRREGULAR_COAST -> {
                        val notchTL = nx < -0.55 && ny < -0.55
                        val notchBR = nx > 0.52 && ny > 0.50
                        val biteR = nx > 0.72 && abs(ny) < 0.25
                        val biteL = nx < -0.72 && ny in 0.15..0.52
                        !(notchTL || notchBR || biteR || biteL)
                    }
                }
                if (inside) out.add(GridPt(x, y))
            }
        }
        return out
    }

    fun generate(spec: LevelSpec): GeneratedSnakeLevel {
        val mask = buildMask(spec.silhouette, spec.cols, spec.rows)
        val maskArr = BooleanArray(spec.cols * spec.rows)
        for (p in mask) maskArr[p.y * spec.cols + p.x] = true

        var best: GeneratedSnakeLevel? = null
        var bestScore = -1f

        val maxAttempts = if (spec.targetMaxArrows >= 200) 2 else 3
        for (attempt in 0 until maxAttempts) {
            val seed = spec.seed + attempt * 1301L
            val arrows = generateOnce(spec, mask, maskArr, seed)
            val report = SnakePhysics.validateLevel(arrows, spec.cols, spec.rows, mask)
            if (!report.solvable) continue

            val inRange = arrows.size in spec.targetMinArrows..spec.targetMaxArrows
            val distFromTarget = when {
                arrows.size < spec.targetMinArrows -> spec.targetMinArrows - arrows.size
                arrows.size > spec.targetMaxArrows -> arrows.size - spec.targetMaxArrows
                else -> 0
            }
            val score = (if (inRange) 10000f else 5000f - distFromTarget * 40f) +
                report.totalTurns * 0.4f +
                report.dependencyWaves * 8f

            if (score > bestScore) {
                bestScore = score
                best = GeneratedSnakeLevel(spec, spec.cols, spec.rows, mask, arrows, report)
            }
            if (inRange && report.dependencyWaves >= 3) {
                return best!!
            }
        }

        return best ?: guaranteedFallback(spec, mask)
    }

    private fun generateOnce(
        spec: LevelSpec,
        mask: Set<GridPt>,
        maskArr: BooleanArray,
        seed: Long,
    ): List<WindingArrow> {
        val rng = Random(seed)
        val cols = spec.cols
        val rows = spec.rows
        val total = cols * rows
        val occ = IntArray(total) { -1 }

        val rayCover = Array<ArrayList<Int>?>(total) { null }
        val capArrows = (total / 2) + 32
        val outEdges = ArrayList<ArrayList<Int>>(capArrows)
        val placed = ArrayList<WindingArrow>(minOf(spec.targetMaxArrows + 8, capArrows))

        var visitStamp = 1
        var rayMarkCounter = 1
        val visited = IntArray(capArrows + 32)
        val targetMark = IntArray(capArrows + 32)
        val queue = IntArray(capArrows + 32)
        val rayMark = IntArray(total)
        val selfMark = IntArray(total)
        var selfMarkCounter = 1

        val blockerBuf = IntArray(maxOf(cols, rows))
        var blockerCount = 0

        val dirs = EscapeDir.entries.toTypedArray()
        val headOrder = mask.toMutableList()
        shuffle(headOrder, rng)

        // Desired arrow count midpoint biased by level seed
        val desiredCount = spec.targetMinArrows + rng.nextInt((spec.targetMaxArrows - spec.targetMinArrows + 1).coerceAtLeast(1))

        fun computeRay(head: GridPt, dir: EscapeDir): Int {
            val rStamp = ++rayMarkCounter
            blockerCount = 0
            var cx = head.x + dir.dx
            var cy = head.y + dir.dy
            while (cx in 0 until cols && cy in 0 until rows) {
                val idx = cy * cols + cx
                rayMark[idx] = rStamp
                val b = occ[idx]
                if (b != -1) {
                    var seen = false
                    for (k in 0 until blockerCount) {
                        if (blockerBuf[k] == b) { seen = true; break }
                    }
                    if (!seen) blockerBuf[blockerCount++] = b
                }
                cx += dir.dx
                cy += dir.dy
            }
            return rStamp
        }

        fun markTargets(): Int {
            val tStamp = ++visitStamp
            for (k in 0 until blockerCount) targetMark[blockerBuf[k]] = tStamp
            return tStamp
        }

        fun cellCreatesCycle(idx: Int, tStamp: Int): Boolean {
            if (blockerCount == 0) return false
            val incoming = rayCover[idx] ?: return false
            val n = incoming.size
            if (n == 0) return false

            for (i in 0 until n) {
                if (targetMark[incoming[i]] == tStamp) return true
            }

            val vStamp = ++visitStamp
            var qH = 0
            var qT = 0
            for (i in 0 until n) {
                val cId = incoming[i]
                if (visited[cId] != vStamp) {
                    visited[cId] = vStamp
                    queue[qT++] = cId
                }
            }
            while (qH < qT) {
                val curr = queue[qH++]
                val edges = outEdges[curr]
                val eSize = edges.size
                for (i in 0 until eSize) {
                    val nxt = edges[i]
                    if (targetMark[nxt] == tStamp) return true
                    if (visited[nxt] != vStamp) {
                        visited[nxt] = vStamp
                        queue[qT++] = nxt
                    }
                }
            }
            return false
        }

        fun pickArchetype(maxLen: Int): ArrowArchetype {
            val roll = rng.nextInt(100)
            return when {
                roll < 16 -> ArrowArchetype.VERY_SHORT
                roll < 34 -> ArrowArchetype.SHORT
                roll < 56 -> ArrowArchetype.MEDIUM
                roll < 68 && maxLen >= 7 -> ArrowArchetype.LONG
                roll < 74 && maxLen >= 10 -> ArrowArchetype.EXTRA_LONG
                roll < 82 -> ArrowArchetype.U_SHAPE
                roll < 90 -> ArrowArchetype.S_SHAPE
                roll < 96 -> ArrowArchetype.ZIGZAG
                else -> ArrowArchetype.SPIRAL
            }
        }

        fun tryGrow(
            head: GridPt,
            dir: EscapeDir,
            minLen: Int,
            maxLen: Int,
            archetype: ArrowArchetype,
        ): List<GridPt>? {
            val neck = head + dir.opposite()
            if (neck.x !in 0 until cols || neck.y !in 0 until rows) return null
            val neckIdx = neck.y * cols + neck.x
            if (!maskArr[neckIdx] || occ[neckIdx] != -1) return null

            val headIdx = head.y * cols + head.x
            val rStamp = computeRay(head, dir)
            val tStamp = markTargets()

            if (cellCreatesCycle(headIdx, tStamp)) return null
            if (cellCreatesCycle(neckIdx, tStamp)) return null

            val sStamp = ++selfMarkCounter
            selfMark[headIdx] = sStamp
            selfMark[neckIdx] = sStamp

            val bodyRev = ArrayList<GridPt>(maxLen.coerceAtLeast(2))
            bodyRev.add(head)
            bodyRev.add(neck)

            val desiredLen = when (archetype) {
                ArrowArchetype.VERY_SHORT -> 2
                ArrowArchetype.SHORT -> (2 + rng.nextInt(2)).coerceIn(minLen, maxLen)
                ArrowArchetype.MEDIUM -> (4 + rng.nextInt(3)).coerceIn(minLen, maxLen)
                ArrowArchetype.LONG -> (7 + rng.nextInt(4)).coerceIn(minLen, maxLen)
                ArrowArchetype.EXTRA_LONG -> (10 + rng.nextInt(6)).coerceIn(minLen, maxLen)
                else -> minLen + rng.nextInt((maxLen - minLen + 1).coerceAtLeast(1))
            }

            var cur = neck
            var lastStep = dir.opposite()
            var turnSign = if (rng.nextBoolean()) 1 else -1

            val candPts = Array<GridPt?>(4) { null }
            val candDirs = arrayOfNulls<EscapeDir>(4)
            val candScores = FloatArray(4)

            while (bodyRev.size < desiredLen) {
                var cCount = 0
                for (d in dirs) {
                    val nx = cur.x + d.dx
                    val ny = cur.y + d.dy
                    if (nx !in 0 until cols || ny !in 0 until rows) continue
                    val idx = ny * cols + nx
                    if (!maskArr[idx] || occ[idx] != -1) continue
                    if (selfMark[idx] == sStamp || rayMark[idx] == rStamp) continue

                    val isTurn = d != lastStep
                    val turnPref = when (archetype) {
                        ArrowArchetype.ZIGZAG -> if (isTurn) 3.0f else 0.2f
                        ArrowArchetype.SPIRAL -> {
                            val expectedTurn = (lastStep.ordinal + turnSign + 4) % 4
                            if (d.ordinal == expectedTurn) 3.4f else if (!isTurn) 1.0f else 0.4f
                        }
                        ArrowArchetype.U_SHAPE -> {
                            if (bodyRev.size == 2 && isTurn) 2.8f else if (!isTurn) 1.6f else 0.5f
                        }
                        ArrowArchetype.S_SHAPE -> if (isTurn && bodyRev.size % 2 == 0) 2.6f else 1.2f
                        else -> if (isTurn) spec.turnChance * 2.2f else (1f - spec.turnChance) * 1.6f
                    }
                    candPts[cCount] = GridPt(nx, ny)
                    candDirs[cCount] = d
                    candScores[cCount] = turnPref + rng.nextFloat() * 1.15f
                    cCount++
                }
                if (cCount == 0) break

                // Selection sort tiny <=4 array
                var pickedPt: GridPt? = null
                var pickedDir: EscapeDir? = null
                val used = BooleanArray(cCount)
                for (tryIdx in 0 until cCount) {
                    var bestI = -1
                    var bestS = -1e9f
                    for (k in 0 until cCount) {
                        if (!used[k] && candScores[k] > bestS) {
                            bestS = candScores[k]
                            bestI = k
                        }
                    }
                    if (bestI == -1) break
                    used[bestI] = true
                    val pt = candPts[bestI]!!
                    if (!cellCreatesCycle(pt.y * cols + pt.x, tStamp)) {
                        pickedPt = pt
                        pickedDir = candDirs[bestI]!!
                        break
                    }
                }
                if (pickedPt == null || pickedDir == null) break

                val pIdx = pickedPt.y * cols + pickedPt.x
                selfMark[pIdx] = sStamp
                bodyRev.add(pickedPt)
                cur = pickedPt
                if (pickedDir != lastStep && archetype == ArrowArchetype.ZIGZAG) {
                    turnSign = -turnSign
                }
                lastStep = pickedDir
            }

            if (bodyRev.size < minLen) return null
            return bodyRev.reversed()
        }

        fun commit(cells: List<GridPt>, dir: EscapeDir, archetype: ArrowArchetype) {
            val id = placed.size
            placed.add(WindingArrow(id, cells, dir, archetype))
            outEdges.add(ArrayList(4))

            for (p in cells) {
                occ[p.y * cols + p.x] = id
            }

            val head = cells.last()
            var cx = head.x + dir.dx
            var cy = head.y + dir.dy
            val seenB = HashSet<Int>(6)
            while (cx in 0 until cols && cy in 0 until rows) {
                val idx = cy * cols + cx
                val b = occ[idx]
                if (b != -1 && b != id && seenB.add(b)) {
                    outEdges[b].add(id)
                }
                var list = rayCover[idx]
                if (list == null) {
                    list = ArrayList(2)
                    rayCover[idx] = list
                }
                list.add(id)
                cx += dir.dx
                cy += dir.dy
            }

            val seenIn = HashSet<Int>(6)
            for (p in cells) {
                val incoming = rayCover[p.y * cols + p.x] ?: continue
                for (i in 0 until incoming.size) {
                    val other = incoming[i]
                    if (other != id && seenIn.add(other)) {
                        outEdges[id].add(other)
                    }
                }
            }
        }

        // Pass 1: Place diverse winding arrows matching exact level archetypes & counts
        for (head in headOrder) {
            if (placed.size >= desiredCount) break
            if (occ[head.y * cols + head.x] != -1) continue

            val dirOrder = dirs.copyOf()
            shuffleArray(dirOrder, rng)
            // Light blocking bias for deeper dependency chains
            if (rng.nextFloat() < spec.blockBias) {
                var bestD = dirOrder[0]
                var bestHits = -1
                for (d in dirOrder) {
                    val h = countRayOcc(head, d, occ, cols, rows)
                    if (h > bestHits) { bestHits = h; bestD = d }
                }
                if (bestHits > 0) {
                    val i0 = dirOrder.indexOf(bestD)
                    if (i0 > 0) { val tmp = dirOrder[0]; dirOrder[0] = dirOrder[i0]; dirOrder[i0] = tmp }
                }
            }

            val arch = pickArchetype(spec.maxArrowLen)
            for (d in dirOrder) {
                val grown = tryGrow(head, d, spec.minArrowLen.coerceAtMost(3), spec.maxArrowLen, arch)
                if (grown != null) {
                    commit(grown, d, arch)
                    break
                }
            }
        }

        // Pass 2: Top up remaining pockets cleanly with short arrows until target range is met
        if (placed.size < spec.targetMinArrows) {
            shuffle(headOrder, rng)
            for (head in headOrder) {
                if (placed.size >= desiredCount) break
                if (occ[head.y * cols + head.x] != -1) continue
                val dirOrder = dirs.copyOf()
                shuffleArray(dirOrder, rng)
                for (d in dirOrder) {
                    val grown = tryGrow(head, d, minLen = 2, maxLen = 3, archetype = ArrowArchetype.SHORT)
                    if (grown != null) {
                        commit(grown, d, if (grown.size <= 2) ArrowArchetype.VERY_SHORT else ArrowArchetype.SHORT)
                        break
                    }
                }
            }
        }

        // Pass 3: Guaranteed 2-cell pocket filler only when silhouette mask is very tight
        if (placed.size < spec.targetMinArrows) {
            for (head in headOrder) {
                if (placed.size >= spec.targetMinArrows) break
                if (occ[head.y * cols + head.x] != -1) continue
                for (d in dirs) {
                    val grown = tryGrow(head, d, minLen = 2, maxLen = 2, archetype = ArrowArchetype.VERY_SHORT)
                    if (grown != null) {
                        commit(grown, d, ArrowArchetype.VERY_SHORT)
                        break
                    }
                }
            }
        }

        return placed
    }

    private fun countRayOcc(head: GridPt, dir: EscapeDir, occ: IntArray, cols: Int, rows: Int): Int {
        var cx = head.x + dir.dx
        var cy = head.y + dir.dy
        var count = 0
        while (cx in 0 until cols && cy in 0 until rows) {
            if (occ[cy * cols + cx] != -1) count++
            cx += dir.dx
            cy += dir.dy
        }
        return count
    }

    private fun <T> shuffle(list: MutableList<T>, rng: Random) {
        for (i in list.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = list[i]; list[i] = list[j]; list[j] = tmp
        }
    }

    private fun shuffleArray(arr: Array<EscapeDir>, rng: Random) {
        for (i in arr.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = arr[i]; arr[i] = arr[j]; arr[j] = tmp
        }
    }

    private fun guaranteedFallback(spec: LevelSpec, mask: Set<GridPt>): GeneratedSnakeLevel {
        val arrows = ArrayList<WindingArrow>()
        var id = 0
        val sortedY = mask.groupBy { it.y }.toSortedMap()
        for ((_, rowCells) in sortedY) {
            val left = rowCells.filter { it.x < spec.cols / 2 }.sortedBy { it.x }
            if (left.size >= 2) arrows.add(WindingArrow(id++, left.reversed(), EscapeDir.LEFT))
            val right = rowCells.filter { it.x >= spec.cols / 2 }.sortedBy { it.x }
            if (right.size >= 2) arrows.add(WindingArrow(id++, right, EscapeDir.RIGHT))
        }
        val report = SnakePhysics.validateLevel(arrows, spec.cols, spec.rows, mask)
        return GeneratedSnakeLevel(spec, spec.cols, spec.rows, mask, arrows, report)
    }
}
