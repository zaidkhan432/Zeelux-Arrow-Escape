package com.example

import com.example.arrowescape.audio.AudioEngine
import com.example.arrowescape.engine.ArrowAnimState
import com.example.arrowescape.engine.ArrowStatus
import com.example.arrowescape.engine.BackgroundPreset
import com.example.arrowescape.engine.BoardSilhouette
import com.example.arrowescape.engine.EscapeCheckResult
import com.example.arrowescape.engine.EscapeDir
import com.example.arrowescape.engine.GridPt
import com.example.arrowescape.engine.LevelCatalog
import com.example.arrowescape.engine.LevelMilestone
import com.example.arrowescape.engine.PraiseTier
import com.example.arrowescape.engine.SnakeGenerator
import com.example.arrowescape.engine.SnakePhysics
import com.example.arrowescape.engine.WindingArrow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class ArrowEscapeEngineTest {

    @Test
    fun windingPathCollisionDetectsBlockingByAnotherArrowsBody() {
        val a1 = WindingArrow(1, listOf(GridPt(0, 1), GridPt(1, 1), GridPt(2, 1), GridPt(3, 1)), EscapeDir.RIGHT)
        val a2 = WindingArrow(2, listOf(GridPt(2, 4), GridPt(2, 3)), EscapeDir.UP)
        val occ = SnakePhysics.buildOccupancy(listOf(a1, a2), cols = 6, rows = 6)

        val blocked = SnakePhysics.checkEscape(a2, occ, cols = 6, rows = 6)
        assertTrue(blocked is EscapeCheckResult.Blocked)
        blocked as EscapeCheckResult.Blocked
        assertEquals(1, blocked.blockerArrowId)
        assertEquals(GridPt(2, 1), blocked.hitCell)
        assertTrue(SnakePhysics.checkEscape(a1, occ, cols = 6, rows = 6) is EscapeCheckResult.Clear)
    }

    @Test
    fun validateLevelRejectsDeadlockSelfOverlapAndDirMismatch() {
        val deadlock = listOf(
            WindingArrow(0, listOf(GridPt(0, 0), GridPt(1, 0)), EscapeDir.RIGHT),
            WindingArrow(1, listOf(GridPt(2, 0), GridPt(2, 1)), EscapeDir.DOWN),
            WindingArrow(2, listOf(GridPt(2, 2), GridPt(1, 2)), EscapeDir.LEFT),
            WindingArrow(3, listOf(GridPt(0, 2), GridPt(0, 1)), EscapeDir.UP),
        )
        assertFalse(SnakePhysics.validateLevel(deadlock, 4, 4).solvable)

        val badDir = listOf(WindingArrow(0, listOf(GridPt(0, 0), GridPt(1, 0)), EscapeDir.UP))
        assertFalse(SnakePhysics.validateLevel(badDir, 4, 4).solvable)

        val selfOverlap = listOf(
            WindingArrow(0, listOf(GridPt(0, 0), GridPt(1, 0), GridPt(0, 0)), EscapeDir.LEFT)
        )
        assertFalse(SnakePhysics.validateLevel(selfOverlap, 4, 4).solvable)
    }

    @Test
    fun snakePolylineSamplingPreservesBodyLengthThroughTurns() {
        val arrow = WindingArrow(
            id = 7,
            cells = listOf(GridPt(1, 3), GridPt(1, 2), GridPt(2, 2), GridPt(2, 1), GridPt(3, 1)),
            dir = EscapeDir.RIGHT,
        )
        val expectedLen = (arrow.cells.size - 1).toFloat()

        for (travel in listOf(0f, 0.5f, 1.25f, 2.5f, 4.0f)) {
            val poly = SnakePhysics.sampleSnakePolyline(arrow, travel, exitExtensionCells = 12f)
            var total = 0f
            for (i in 1 until poly.size) {
                total += hypot(poly[i].x - poly[i - 1].x, poly[i].y - poly[i - 1].y)
            }
            assertTrue("Arc length mismatch at travel=$travel: $total vs $expectedLen", abs(total - expectedLen) < 0.05f)
            assertEquals(arrow.head.x + 0.5f + travel, poly.last().x, 0.02f)
            assertEquals(arrow.head.y + 0.5f, poly.last().y, 0.02f)
        }
    }

    @Test
    fun hitTestingPicksClosestWindingArrowSegment() {
        val a1 = WindingArrow(1, listOf(GridPt(0, 0), GridPt(0, 1), GridPt(1, 1)), EscapeDir.RIGHT)
        val a2 = WindingArrow(2, listOf(GridPt(3, 0), GridPt(3, 1), GridPt(3, 2)), EscapeDir.DOWN)
        val anims = mapOf(1 to ArrowAnimState(ArrowStatus.IDLE), 2 to ArrowAnimState(ArrowStatus.IDLE))

        assertEquals(1, SnakePhysics.findTappedArrow(0.55f, 1.48f, listOf(a1, a2), anims)?.id)
        assertEquals(2, SnakePhysics.findTappedArrow(3.48f, 1.50f, listOf(a1, a2), anims)?.id)
        assertNull(SnakePhysics.findTappedArrow(2.3f, 2.5f, listOf(a1, a2), anims, maxDistCells = 0.42f))
    }

    @Test
    fun all500UltimateLevelsAreUniqueSolvableAndHitArrowTargets() {
        assertEquals(500, LevelCatalog.TOTAL_LEVELS)
        assertEquals(500, LevelCatalog.allLevels.size)
        assertEquals(20, LevelCatalog.TOTAL_GROUPS)
        assertEquals(18, BoardSilhouette.entries.size)

        val signatures = HashSet<String>(500)
        val tiersSeen = HashSet<String>()
        val silhouettesSeen = HashSet<BoardSilhouette>()
        val shortfalls = ArrayList<String>()

        for (spec in LevelCatalog.allLevels) {
            tiersSeen.add(spec.tierLabel)
            silhouettesSeen.add(spec.silhouette)

            val gen = SnakeGenerator.generate(spec)
            assertTrue(
                "Level ${spec.levelNumber} (${spec.title}) unsolvable: ${gen.validation.reason}",
                gen.validation.solvable,
            )
            assertTrue("Level ${spec.levelNumber} needs winding turns", gen.validation.totalTurns >= 2)
            assertTrue("Duplicate signature at level ${spec.levelNumber}", signatures.add(gen.signature()))

            val occ = SnakePhysics.buildOccupancy(gen.arrows, gen.cols, gen.rows)
            val hint = SnakePhysics.pickHintArrow(gen.arrows, occ, gen.cols, gen.rows)
            assertTrue(
                "Hint must always be clear on level ${spec.levelNumber}",
                hint != null && SnakePhysics.checkEscape(hint, occ, gen.cols, gen.rows) is EscapeCheckResult.Clear,
            )

            val c = gen.arrows.size
            val ok = when (spec.levelNumber) {
                1 -> c in 20..55
                2 -> c in 38..75
                3 -> c in 58..105
                4 -> c in 95..155
                5 -> c in 145..225
                else -> c in 185..310
            }
            if (!ok) {
                shortfalls.add("L${spec.levelNumber}(${spec.silhouette},${gen.cols}x${gen.rows}): $c vs ${spec.targetMinArrows}..${spec.targetMaxArrows}")
            }
        }

        assertEquals(500, signatures.size)
        assertEquals("Must cover all 13 difficulty tiers", 13, tiersSeen.size)
        assertEquals("Must cover all 18 silhouettes", 18, silhouettesSeen.size)
        assertTrue(
            "Arrow count shortfalls (${shortfalls.size}): ${shortfalls.take(15).joinToString(", ")}",
            shortfalls.isEmpty(),
        )

        // Determinism check across sample levels + Daily Challenge
        for (lvl in listOf(1, 6, 75, 300, 500)) {
            val a = SnakeGenerator.generate(LevelCatalog.getSpec(lvl))
            val b = SnakeGenerator.generate(LevelCatalog.getSpec(lvl))
            assertEquals(a.arrows, b.arrows)
        }
        val dailySpec = LevelCatalog.getDailySpec(20261228)
        val dailyGen = SnakeGenerator.generate(dailySpec)
        assertTrue(dailyGen.validation.solvable)
        assertTrue("Daily challenge count ${dailyGen.arrows.size}", dailyGen.arrows.size in 185..300)
    }

    @Test
    fun praiseMilestonesThemesAndAudioGainWorkAsExpected() {
        assertEquals(PraiseTier.GOOD_JOB, PraiseTier.forMove(1, 1, 10))
        assertEquals(PraiseTier.VERY_GOOD, PraiseTier.forMove(3, 3, 10))
        assertEquals(PraiseTier.EXCELLENT, PraiseTier.forMove(5, 5, 10))
        assertEquals(PraiseTier.FANTASTIC, PraiseTier.forMove(8, 8, 10))
        assertEquals(PraiseTier.AMAZING, PraiseTier.forMove(12, 12, 20))
        assertEquals(PraiseTier.PERFECT, PraiseTier.forMove(16, 16, 30))
        assertEquals(PraiseTier.MASTER_SOLVER, PraiseTier.forMove(25, 25, 60))
        assertNull(PraiseTier.forMove(10, 10, 10))

        assertEquals(8, LevelMilestone.entries.size)
        assertEquals(BackgroundPreset.PURE_WHITE, BackgroundPreset.entries.first())
        assertTrue(BackgroundPreset.PURE_WHITE.isUnlocked(emptySet(), 0))
        assertFalse(BackgroundPreset.DARK_NAVY.isUnlocked(emptySet(), 5))
        assertTrue(BackgroundPreset.DARK_NAVY.isUnlocked(setOf(BackgroundPreset.DARK_NAVY.name), 5))
        assertTrue(BackgroundPreset.DARK_NAVY.isUnlocked(emptySet(), 50))
        assertEquals(0f, AudioEngine.computeGain(0.8f, enabled = false), 0.001f)
        assertEquals(0.65f, AudioEngine.computeGain(0.65f, enabled = true), 0.001f)
    }
}
