package com.example.arrowescape.engine

data class GridPt(val x: Int, val y: Int) {
    operator fun plus(dir: EscapeDir): GridPt = GridPt(x + dir.dx, y + dir.dy)
}

enum class EscapeDir(val dx: Int, val dy: Int, val label: String) {
    UP(0, -1, "Up"),
    RIGHT(1, 0, "Right"),
    DOWN(0, 1, "Down"),
    LEFT(-1, 0, "Left");

    fun opposite(): EscapeDir = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
    }

    companion object {
        fun between(from: GridPt, to: GridPt): EscapeDir? = when {
            to.x == from.x && to.y == from.y - 1 -> UP
            to.x == from.x + 1 && to.y == from.y -> RIGHT
            to.x == from.x && to.y == from.y + 1 -> DOWN
            to.x == from.x - 1 && to.y == from.y -> LEFT
            else -> null
        }
    }
}

enum class ArrowArchetype(val label: String) {
    VERY_SHORT("Very Short"),
    SHORT("Short"),
    MEDIUM("Medium"),
    LONG("Long"),
    EXTRA_LONG("Extra Long"),
    SNAKE("Snake"),
    U_SHAPE("U-Shape"),
    S_SHAPE("S-Shape"),
    ZIGZAG("Zigzag"),
    SPIRAL("Spiral"),
}

/**
 * A continuous winding arrow made of contiguous orthogonal grid cells
 * ordered from [cells].first() (tail) to [cells].last() (arrowhead).
 * [dir] always equals the direction from the neck cell to the head cell.
 */
data class WindingArrow(
    val id: Int,
    val cells: List<GridPt>,
    val dir: EscapeDir,
    val archetype: ArrowArchetype = ArrowArchetype.SNAKE,
) {
    val tail: GridPt get() = cells.first()
    val head: GridPt get() = cells.last()
    val lengthCells: Int get() = cells.size

    val turnCount: Int
        get() {
            if (cells.size < 3) return 0
            var turns = 0
            var prev = EscapeDir.between(cells[0], cells[1])
            for (i in 1 until cells.lastIndex) {
                val cur = EscapeDir.between(cells[i], cells[i + 1])
                if (cur != null && prev != null && cur != prev) turns++
                prev = cur
            }
            return turns
        }
}

enum class ArrowStatus {
    IDLE,
    EXITING,
    ERROR_RED,
    ESCAPED,
}

data class ArrowAnimState(
    val status: ArrowStatus = ArrowStatus.IDLE,
    val travelCells: Float = 0f,
    val exitDistanceCells: Float = 0f,
    val errorTimerSec: Float = 0f,
    val errorDurationSec: Float = 1.05f,
    val nudgeCells: Float = 0f,
    val isHinted: Boolean = false,
)

sealed class EscapeCheckResult {
    data class Clear(val rayCellsToEdge: Int) : EscapeCheckResult()
    data class Blocked(
        val blockerArrowId: Int,
        val hitCell: GridPt,
        val freeGapCells: Int,
    ) : EscapeCheckResult()
}

data class ValidationReport(
    val solvable: Boolean,
    val reason: String? = null,
    val solutionOrder: List<Int> = emptyList(),
    val initialOpenCount: Int = 0,
    val dependencyWaves: Int = 0,
    val totalTurns: Int = 0,
    val avgLength: Float = 0f,
)

enum class BoardSilhouette(val label: String) {
    SQUARE("Square"),
    WIDE_RECT("Wide Grid"),
    TALL_VERTICAL("Tall Vertical"),
    HORIZONTAL_BAND("Horizontal"),
    CIRCLE("Circle"),
    DIAMOND("Diamond"),
    OCTAGON("Octagon"),
    CROSS("Crossroad"),
    FRAME_HOLE("Vault Frame"),
    HOURGLASS("Hourglass"),
    ARCH_GATE("Archway"),
    CROWN("Crown"),
    KNIGHT_PEDESTAL("Knight"),
    STAR_CLUSTER("Star"),
    TWIN_HALL("Twin Hall"),
    BASTION("Bastion"),
    LABYRINTH("Labyrinth"),
    IRREGULAR_COAST("Irregular"),
}

data class LevelSpec(
    val levelNumber: Int,
    val title: String,
    val tierLabel: String,
    val cols: Int,
    val rows: Int,
    val silhouette: BoardSilhouette,
    val targetMinArrows: Int,
    val targetMaxArrows: Int,
    val minArrowLen: Int,
    val maxArrowLen: Int,
    val turnChance: Float,
    val blockBias: Float,
    val accentHex: Long,
    val seed: Long,
    val isDailyChallenge: Boolean = false,
)

data class GeneratedSnakeLevel(
    val spec: LevelSpec,
    val cols: Int,
    val rows: Int,
    val maskCells: Set<GridPt>,
    val arrows: List<WindingArrow>,
    val validation: ValidationReport,
) {
    fun signature(): String {
        val sb = StringBuilder(arrows.size * 10 + 24)
        sb.append(cols).append('x').append(rows).append(':').append(spec.silhouette.ordinal).append('|')
        for (i in 0 until minOf(arrows.size, 40)) {
            val a = arrows[i]
            sb.append(a.head.x).append(',').append(a.head.y).append(a.dir.ordinal).append('L').append(a.lengthCells).append(';')
        }
        sb.append('#').append(arrows.size)
        return sb.toString()
    }
}

enum class PraiseTier(
    val headline: String,
    val subtitle: String,
    val isMajor: Boolean,
) {
    GOOD_JOB("GOOD JOB!", "Clean escape", false),
    VERY_GOOD("VERY GOOD!", "Smooth path", false),
    EXCELLENT("EXCELLENT!", "Great flow", true),
    FANTASTIC("FANTASTIC!", "Sharp sequence", true),
    AMAZING("AMAZING!", "Brilliant clear", true),
    PERFECT("PERFECT!", "Flawless run!", true),
    MASTER_SOLVER("MASTER SOLVER!", "Extraordinary chain!", true);

    companion object {
        fun forMove(streak: Int, cleared: Int, total: Int): PraiseTier? {
            if (cleared >= total) return null
            return when {
                streak == 25 || (streak > 25 && streak % 15 == 0) -> MASTER_SOLVER
                streak >= 16 && streak % 8 == 0 -> PERFECT
                streak == 12 -> AMAZING
                streak == 8 -> FANTASTIC
                streak == 5 -> EXCELLENT
                streak == 3 -> VERY_GOOD
                cleared == 1 -> GOOD_JOB
                total >= 40 && cleared == total / 2 -> MASTER_SOLVER
                else -> null
            }
        }
    }
}

enum class LevelMilestone(
    val requiredLevels: Int,
    val title: String,
    val rewardHints: Int,
    val rewardCoins: Int,
) {
    M10(10, "10 Levels Cleared", 2, 100),
    M25(25, "25 Levels Cleared", 2, 200),
    M50(50, "50 Levels Cleared", 3, 350),
    M100(100, "100 Levels Cleared", 3, 600),
    M200(200, "200 Levels Cleared", 4, 1000),
    M300(300, "300 Levels Cleared", 4, 1500),
    M400(400, "400 Levels Cleared", 5, 2200),
    M500(500, "500 Levels Champion", 10, 5000);

    companion object {
        fun newlyUnlocked(completedCount: Int, unlocked: Set<Int>): List<LevelMilestone> =
            entries.filter { completedCount >= it.requiredLevels && it.requiredLevels !in unlocked }
    }
}

enum class BackgroundPreset(
    val label: String,
    val bgHex: Long,
    val isDark: Boolean,
    val coinCost: Int = 0,
    val unlockAtLevels: Int = 0,
) {
    PURE_WHITE("Classic White", 0xFFFFFFFF, false, coinCost = 0, unlockAtLevels = 0),
    LIGHT_GREY("Light Grey", 0xFFE5E7EB, false, coinCost = 60, unlockAtLevels = 10),
    SOFT_BLUE("Ocean Blue", 0xFFE0F2FE, false, coinCost = 120, unlockAtLevels = 25),
    SOFT_PURPLE("Soft Purple", 0xFFF3E8FF, false, coinCost = 140, unlockAtLevels = 35),
    DARK_NAVY("Midnight Navy", 0xFF0F172A, true, coinCost = 180, unlockAtLevels = 50),
    BLACK("Black", 0xFF05070B, true, coinCost = 220, unlockAtLevels = 75),
    CUSTOM_IMAGE("Gallery Image", 0xFFFFFFFF, false, coinCost = 0, unlockAtLevels = 0);

    fun isUnlocked(unlockedPresets: Set<String>, completedLevels: Int): Boolean =
        coinCost == 0 || name in unlockedPresets || completedLevels >= unlockAtLevels
}

data class PraiseBannerEvent(
    val id: Long,
    val tier: PraiseTier,
    val streak: Int,
)

data class PtF(val x: Float, val y: Float)

data class DottedTrailPoint(
    val x: Float,
    val y: Float,
    val life: Float,
    val maxLife: Float,
)

data class EscapeParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val radius: Float,
    val colorKey: Int,
)
