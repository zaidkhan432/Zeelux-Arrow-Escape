package com.example.arrowescape.engine

/**
 * Ultimate Edition 500-level progression catalog for ZEELUX ARROW ESCAPE.
 * Follows the exact arrow count targets:
 *  - Level 1:        20–50 arrows
 *  - Level 2:        40–70 arrows
 *  - Level 3:        60–100 arrows
 *  - Level 4:        100–150 arrows
 *  - Level 5:        150–220 arrows
 *  - Level 6:        200–300 arrows
 *  - Levels 7–500:   200–300 arrows (escalating winding turns, shape complexity & dependency depth)
 *
 * Across all 13 requested difficulty grades and 18 distinct board silhouettes,
 * plus an offline deterministic Daily Challenge.
 */
object LevelCatalog {

    const val TOTAL_LEVELS = 500
    const val GROUP_SIZE = 25
    const val TOTAL_GROUPS = TOTAL_LEVELS / GROUP_SIZE // 20 groups of 25

    private val silhouettes = BoardSilhouette.entries.toList()

    private val accents = longArrayOf(
        0xFF4F46E5, 0xFF0E9AA7, 0xFF2563EB, 0xFF059669, 0xFFD97706,
        0xFFE11D48, 0xFF7C3AED, 0xFF0F766E, 0xFF4338CA, 0xFFB45309,
    )

    private val adjectives = listOf(
        "Silent", "Winding", "Crisp", "Deep", "Twin",
        "Iron", "Prism", "Hidden", "Grand", "Outer",
        "Noble", "Swift", "Dense", "Echo", "Cipher",
        "Shadow", "Bright", "Locked", "Vault", "Apex",
    )

    private val nouns = listOf(
        "Path", "Loop", "Maze", "Turn", "Chain",
        "Weave", "Knot", "Hall", "Gate", "Arch",
        "Crown", "Spire", "Core", "Field", "Bridge",
        "Serpent", "Chamber", "Citadel", "Nexus", "Labyrinth",
    )

    fun tierForLevel(lvl: Int): String = when (lvl.coerceIn(1, TOTAL_LEVELS)) {
        in 1..10 -> "Challenging Intro"
        in 11..25 -> "Intermediate"
        in 26..50 -> "Hard"
        in 51..75 -> "Very Hard"
        in 76..100 -> "Advanced"
        in 101..150 -> "Expert"
        in 151..200 -> "Master"
        in 201..250 -> "Extreme"
        in 251..300 -> "Insane"
        in 301..350 -> "Legendary"
        in 351..400 -> "Nightmare"
        in 401..450 -> "Impossible Challenge"
        else -> "Ultimate Master Challenge"
    }

    fun getSpec(levelNumber: Int): LevelSpec {
        val lvl = levelNumber.coerceIn(1, TOTAL_LEVELS)
        val tier = tierForLevel(lvl)
        val accent = accents[(lvl / 10) % accents.size]
        val seed = lvl * 100003L + (lvl % 17) * 7919L + 131L

        return when (lvl) {
            1 -> LevelSpec(1, "First Turn", tier, 11, 13, BoardSilhouette.SQUARE, 20, 50, 2, 6, 0.62f, 0.56f, accent, seed)
            2 -> LevelSpec(2, "Quiet Maze", tier, 14, 16, BoardSilhouette.BASTION, 40, 70, 2, 7, 0.66f, 0.62f, accent, seed)
            3 -> LevelSpec(3, "Winding Hall", tier, 18, 20, BoardSilhouette.DIAMOND, 60, 100, 2, 8, 0.70f, 0.68f, accent, seed)
            4 -> LevelSpec(4, "Open Frame", tier, 23, 25, BoardSilhouette.FRAME_HOLE, 100, 150, 2, 9, 0.74f, 0.74f, accent, seed)
            5 -> LevelSpec(5, "Twin Loops", tier, 28, 30, BoardSilhouette.OCTAGON, 150, 220, 2, 10, 0.78f, 0.78f, accent, seed)
            6 -> LevelSpec(6, "Iron Weave", tier, 33, 35, BoardSilhouette.WIDE_RECT, 200, 300, 2, 11, 0.80f, 0.82f, accent, seed)
            else -> buildUltimateSpec(lvl, tier, accent, seed)
        }
    }

    /** Offline deterministic daily challenge seeded strictly from local YYYYMMDD key. */
    fun getDailySpec(dayKey: Int): LevelSpec {
        val silhouette = silhouettes[kotlin.math.abs(dayKey) % silhouettes.size]
        val (cols, rows) = dimsForSilhouette(silhouette, baseSize = 35)
        val accent = accents[kotlin.math.abs(dayKey / 3) % accents.size]
        val seed = dayKey.toLong() * 31337L + 9001L
        return LevelSpec(
            levelNumber = 0,
            title = "Daily Puzzle",
            tierLabel = "Daily Challenge",
            cols = cols,
            rows = rows,
            silhouette = silhouette,
            targetMinArrows = 200,
            targetMaxArrows = 280,
            minArrowLen = 2,
            maxArrowLen = 16,
            turnChance = 0.86f,
            blockBias = 0.90f,
            accentHex = accent,
            seed = seed,
            isDailyChallenge = true,
        )
    }

    private fun buildUltimateSpec(lvl: Int, tier: String, accent: Long, seed: Long): LevelSpec {
        val p = (lvl - 7).toFloat() / (TOTAL_LEVELS - 7).toFloat()
        val silhouette = silhouettes[(lvl * 7 + lvl / 13) % silhouettes.size]
        val wave = (lvl * 19) % 48
        val baseDim = 33 + (p * 5.0f).toInt() + (wave / 24)
        val (cols, rows) = dimsForSilhouette(silhouette, baseSize = baseDim.coerceIn(33, 39))

        // Target strictly inside 200..300 arrows with progressive density
        val minA = (200 + (p * 26f).toInt() + (wave / 4)).coerceIn(200, 238)
        val maxA = (minA + 42 + (p * 20f).toInt()).coerceIn(245, 300)

        // Progressive complexity: longer winding bodies, tighter turns, deeper blocking chains
        val minLen = 2
        val maxLen = (11 + (p * 11f).toInt()).coerceIn(11, 22)
        val turnChance = (0.78f + p * 0.16f).coerceIn(0.78f, 0.94f)
        val blockBias = (0.80f + p * 0.17f).coerceIn(0.80f, 0.97f)
        val title = "${adjectives[(lvl * 5 + 3) % adjectives.size]} ${nouns[(lvl * 11 + silhouette.ordinal) % nouns.size]}"

        return LevelSpec(
            levelNumber = lvl,
            title = title,
            tierLabel = tier,
            cols = cols,
            rows = rows,
            silhouette = silhouette,
            targetMinArrows = minA,
            targetMaxArrows = maxA,
            minArrowLen = minLen,
            maxArrowLen = maxLen,
            turnChance = turnChance,
            blockBias = blockBias,
            accentHex = accent,
            seed = seed,
        )
    }

    private fun dimsForSilhouette(s: BoardSilhouette, baseSize: Int): Pair<Int, Int> {
        val b = baseSize.coerceIn(11, 40)
        return when (s) {
            BoardSilhouette.WIDE_RECT -> (b + 4).coerceAtMost(42) to (b - 2).coerceAtLeast(24)
            BoardSilhouette.HORIZONTAL_BAND -> (b + 6).coerceAtMost(44) to (b - 3).coerceAtLeast(24)
            BoardSilhouette.TALL_VERTICAL -> (b - 2).coerceAtLeast(24) to (b + 5).coerceAtMost(44)
            BoardSilhouette.CIRCLE,
            BoardSilhouette.DIAMOND,
            BoardSilhouette.STAR_CLUSTER,
            BoardSilhouette.KNIGHT_PEDESTAL,
            BoardSilhouette.ARCH_GATE,
            BoardSilhouette.CROWN,
            BoardSilhouette.HOURGLASS,
            BoardSilhouette.CROSS,
            BoardSilhouette.TWIN_HALL -> (b + 5).coerceAtMost(44) to (b + 5).coerceAtMost(44)
            BoardSilhouette.FRAME_HOLE,
            BoardSilhouette.IRREGULAR_COAST,
            BoardSilhouette.LABYRINTH,
            BoardSilhouette.OCTAGON,
            BoardSilhouette.BASTION -> (b + 3).coerceAtMost(42) to (b + 3).coerceAtMost(42)
            BoardSilhouette.SQUARE -> b to (b + 2).coerceAtMost(42)
        }
    }

    fun groupLabel(groupIndex: Int): String {
        val start = groupIndex * GROUP_SIZE + 1
        val end = minOf(start + GROUP_SIZE - 1, TOTAL_LEVELS)
        return "$start–$end"
    }

    fun groupRange(groupIndex: Int): IntRange {
        val start = groupIndex * GROUP_SIZE + 1
        val end = minOf(start + GROUP_SIZE - 1, TOTAL_LEVELS)
        return start..end
    }

    fun groupIndexForLevel(lvl: Int): Int =
        ((lvl.coerceIn(1, TOTAL_LEVELS) - 1) / GROUP_SIZE).coerceIn(0, TOTAL_GROUPS - 1)

    val allLevels: List<LevelSpec> by lazy { (1..TOTAL_LEVELS).map { getSpec(it) } }
}
