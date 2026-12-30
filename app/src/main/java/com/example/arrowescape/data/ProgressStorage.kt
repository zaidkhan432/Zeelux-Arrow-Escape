package com.example.arrowescape.data

import android.content.Context
import com.example.arrowescape.engine.BackgroundPreset
import com.example.arrowescape.engine.LevelCatalog
import org.json.JSONArray
import org.json.JSONObject

data class EscapeLevelRecord(
    val levelNumber: Int,
    val stars: Int = 0,
    val bestHeartsLeft: Int = 0,
    val bestTimeSec: Int = 0,
    val completedCount: Int = 0,
)

data class EscapeAudioSettings(
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.50f,
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val vibrationEnabled: Boolean = true,
    val dottedTrailEnabled: Boolean = true,
    val backgroundPreset: BackgroundPreset = BackgroundPreset.PURE_WHITE,
    val customBgPath: String? = null,
)

data class SavedEscapeProgress(
    val highestUnlockedLevel: Int = 1,
    val records: Map<Int, EscapeLevelRecord> = emptyMap(),
    val totalEscapedArrows: Int = 0,
    val totalMistakes: Int = 0,
    val totalPlayTimeSec: Int = 0,
    val bestStreak: Int = 0,
    val coins: Int = 0,
    val hintsRemaining: Int = DEFAULT_HINTS,
    val dailyCompletedCount: Int = 0,
    val lastDailyCompletedDay: Int = 0,
    val unlockedMilestones: Set<Int> = emptySet(),
    val unlockedThemes: Set<String> = setOf(BackgroundPreset.PURE_WHITE.name),
    val settings: EscapeAudioSettings = EscapeAudioSettings(),
) {
    val completedCount: Int get() = records.values.count { it.completedCount > 0 }
    val totalStars: Int get() = records.values.sumOf { it.stars }
    val accuracyPercent: Int
        get() {
            val attempts = totalEscapedArrows + totalMistakes
            return if (attempts <= 0) 100 else ((totalEscapedArrows * 100f) / attempts).toInt().coerceIn(0, 100)
        }

    companion object {
        const val DEFAULT_HINTS = 5
    }
}

/**
 * Offline SharedPreferences JSON persistence for the Ultimate Edition 500-level ZEELUX ARROW ESCAPE.
 * Automatically migrates legacy progress_v1 saves to progress_v2 without losing records, stars, or settings.
 */
class ProgressStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): SavedEscapeProgress {
        val rawV2 = prefs.getString(KEY_JSON_V2, null)
        if (rawV2 != null) {
            return runCatching { decode(rawV2) }.getOrElse { SavedEscapeProgress() }
        }
        val rawV1 = prefs.getString(KEY_JSON_V1, null) ?: return SavedEscapeProgress()
        val migrated = runCatching { decode(rawV1) }.getOrElse { SavedEscapeProgress() }
        save(migrated)
        return migrated
    }

    fun save(progress: SavedEscapeProgress) {
        prefs.edit().putString(KEY_JSON_V2, encode(progress)).apply()
    }

    fun clearAll() {
        prefs.edit().remove(KEY_JSON_V2).remove(KEY_JSON_V1).apply()
    }

    companion object {
        private const val PREFS_NAME = "zeelux_winding_arrow_escape_prefs"
        private const val KEY_JSON_V1 = "progress_v1"
        private const val KEY_JSON_V2 = "progress_v2"

        fun encode(p: SavedEscapeProgress): String {
            val root = JSONObject()
            root.put("highestUnlockedLevel", p.highestUnlockedLevel.coerceIn(1, LevelCatalog.TOTAL_LEVELS))
            root.put("totalEscapedArrows", p.totalEscapedArrows.coerceAtLeast(0))
            root.put("totalMistakes", p.totalMistakes.coerceAtLeast(0))
            root.put("totalPlayTimeSec", p.totalPlayTimeSec.coerceAtLeast(0))
            root.put("bestStreak", p.bestStreak.coerceAtLeast(0))
            root.put("coins", p.coins.coerceAtLeast(0))
            root.put("hintsRemaining", p.hintsRemaining.coerceAtLeast(0))
            root.put("dailyCompletedCount", p.dailyCompletedCount.coerceAtLeast(0))
            root.put("lastDailyCompletedDay", p.lastDailyCompletedDay.coerceAtLeast(0))

            val miles = JSONArray()
            p.unlockedMilestones.sorted().forEach { miles.put(it) }
            root.put("unlockedMilestones", miles)

            val themes = JSONArray()
            (p.unlockedThemes + BackgroundPreset.PURE_WHITE.name).sorted().forEach { themes.put(it) }
            root.put("unlockedThemes", themes)

            val recs = JSONObject()
            p.records.forEach { (lvl, r) ->
                recs.put(
                    lvl.toString(),
                    JSONObject().apply {
                        put("levelNumber", r.levelNumber)
                        put("stars", r.stars)
                        put("bestHeartsLeft", r.bestHeartsLeft)
                        put("bestTimeSec", r.bestTimeSec)
                        put("completedCount", r.completedCount)
                    },
                )
            }
            root.put("records", recs)

            val s = p.settings
            root.put(
                "settings",
                JSONObject().apply {
                    put("musicEnabled", s.musicEnabled)
                    put("musicVolume", s.musicVolume.toDouble())
                    put("sfxEnabled", s.sfxEnabled)
                    put("sfxVolume", s.sfxVolume.toDouble())
                    put("vibrationEnabled", s.vibrationEnabled)
                    put("dottedTrailEnabled", s.dottedTrailEnabled)
                    put("backgroundPreset", s.backgroundPreset.name)
                    if (!s.customBgPath.isNullOrBlank()) {
                        put("customBgPath", s.customBgPath)
                    }
                },
            )
            return root.toString()
        }

        fun decode(raw: String): SavedEscapeProgress {
            val root = JSONObject(raw)
            val recMap = LinkedHashMap<Int, EscapeLevelRecord>()
            val recObj = root.optJSONObject("records")
            if (recObj != null) {
                val keys = recObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = recObj.optJSONObject(key) ?: continue
                    val lvl = obj.optInt("levelNumber", key.toIntOrNull() ?: continue)
                    if (lvl !in 1..LevelCatalog.TOTAL_LEVELS) continue
                    recMap[lvl] = EscapeLevelRecord(
                        levelNumber = lvl,
                        stars = obj.optInt("stars", 0).coerceIn(0, 3),
                        bestHeartsLeft = obj.optInt("bestHeartsLeft", 0).coerceIn(0, 3),
                        bestTimeSec = obj.optInt("bestTimeSec", 0).coerceAtLeast(0),
                        completedCount = obj.optInt("completedCount", 0).coerceAtLeast(0),
                    )
                }
            }

            val mileSet = LinkedHashSet<Int>()
            val mileArr = root.optJSONArray("unlockedMilestones")
            if (mileArr != null) {
                for (i in 0 until mileArr.length()) {
                    val v = mileArr.optInt(i, -1)
                    if (v > 0) mileSet.add(v)
                }
            }

            val themeSet = LinkedHashSet<String>().apply { add(BackgroundPreset.PURE_WHITE.name) }
            val themeArr = root.optJSONArray("unlockedThemes")
            if (themeArr != null) {
                for (i in 0 until themeArr.length()) {
                    val name = themeArr.optString(i, "")
                    if (name.isNotBlank()) themeSet.add(name)
                }
            }

            val sObj = root.optJSONObject("settings")
            val settings = if (sObj != null) {
                val presetName = sObj.optString("backgroundPreset", BackgroundPreset.PURE_WHITE.name)
                val preset = runCatching { BackgroundPreset.valueOf(presetName) }
                    .getOrDefault(BackgroundPreset.PURE_WHITE)
                val bgPath = sObj.optString("customBgPath", "").takeIf { it.isNotBlank() }
                EscapeAudioSettings(
                    musicEnabled = sObj.optBoolean("musicEnabled", true),
                    musicVolume = sObj.optDouble("musicVolume", 0.50).toFloat().coerceIn(0f, 1f),
                    sfxEnabled = sObj.optBoolean("sfxEnabled", true),
                    sfxVolume = sObj.optDouble("sfxVolume", 0.85).toFloat().coerceIn(0f, 1f),
                    vibrationEnabled = sObj.optBoolean("vibrationEnabled", true),
                    dottedTrailEnabled = sObj.optBoolean("dottedTrailEnabled", true),
                    backgroundPreset = preset,
                    customBgPath = bgPath,
                )
            } else {
                EscapeAudioSettings()
            }

            return SavedEscapeProgress(
                highestUnlockedLevel = root.optInt("highestUnlockedLevel", 1).coerceIn(1, LevelCatalog.TOTAL_LEVELS),
                records = recMap,
                totalEscapedArrows = root.optInt("totalEscapedArrows", 0).coerceAtLeast(0),
                totalMistakes = root.optInt("totalMistakes", 0).coerceAtLeast(0),
                totalPlayTimeSec = root.optInt("totalPlayTimeSec", 0).coerceAtLeast(0),
                bestStreak = root.optInt("bestStreak", 0).coerceAtLeast(0),
                coins = root.optInt("coins", 0).coerceAtLeast(0),
                hintsRemaining = root.optInt("hintsRemaining", SavedEscapeProgress.DEFAULT_HINTS).coerceAtLeast(0),
                dailyCompletedCount = root.optInt("dailyCompletedCount", 0).coerceAtLeast(0),
                lastDailyCompletedDay = root.optInt("lastDailyCompletedDay", 0).coerceAtLeast(0),
                unlockedMilestones = mileSet,
                unlockedThemes = themeSet,
                settings = settings,
            )
        }
    }
}
