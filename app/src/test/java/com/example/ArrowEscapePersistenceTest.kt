package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.arrowescape.data.EscapeAudioSettings
import com.example.arrowescape.data.EscapeLevelRecord
import com.example.arrowescape.data.ProgressStorage
import com.example.arrowescape.data.SavedEscapeProgress
import com.example.arrowescape.engine.BackgroundPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArrowEscapePersistenceTest {

    @Test
    fun appNameIsZeeLuxArrowEscape() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("ZeeLux Arrow Escape", ctx.getString(R.string.app_name))
    }

    @Test
    fun storageRoundTripsCoinsMistakesDailyThemesAndTrailToggle() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val storage = ProgressStorage(ctx)
        storage.clearAll()

        val saved = SavedEscapeProgress(
            highestUnlockedLevel = 342,
            records = mapOf(
                1 to EscapeLevelRecord(1, stars = 3, bestHeartsLeft = 3, bestTimeSec = 24, completedCount = 2),
                341 to EscapeLevelRecord(341, stars = 2, bestHeartsLeft = 2, bestTimeSec = 112, completedCount = 1),
            ),
            totalEscapedArrows = 4280,
            totalMistakes = 120,
            totalPlayTimeSec = 3850,
            bestStreak = 31,
            coins = 940,
            hintsRemaining = 14,
            dailyCompletedCount = 7,
            lastDailyCompletedDay = 20261228,
            unlockedMilestones = setOf(10, 25, 50, 100),
            unlockedThemes = setOf(BackgroundPreset.PURE_WHITE.name, BackgroundPreset.DARK_NAVY.name),
            settings = EscapeAudioSettings(
                musicEnabled = false,
                musicVolume = 0.35f,
                sfxEnabled = true,
                sfxVolume = 0.92f,
                vibrationEnabled = false,
                dottedTrailEnabled = false,
                backgroundPreset = BackgroundPreset.DARK_NAVY,
                customBgPath = "/data/user/0/com.zeelux.arrowescape/files/custom_bg.jpg",
            ),
        )
        storage.save(saved)
        val restored = storage.load()

        assertEquals(342, restored.highestUnlockedLevel)
        assertEquals(2, restored.completedCount)
        assertEquals(5, restored.totalStars)
        assertEquals(4280, restored.totalEscapedArrows)
        assertEquals(120, restored.totalMistakes)
        assertEquals(3850, restored.totalPlayTimeSec)
        assertEquals(940, restored.coins)
        assertEquals(7, restored.dailyCompletedCount)
        assertEquals(20261228, restored.lastDailyCompletedDay)
        assertEquals(setOf(BackgroundPreset.PURE_WHITE.name, BackgroundPreset.DARK_NAVY.name), restored.unlockedThemes)
        assertFalse(restored.settings.dottedTrailEnabled)
        assertEquals(BackgroundPreset.DARK_NAVY, restored.settings.backgroundPreset)
    }

    @Test
    fun storageMigratesLegacyProgressV1ToV2WithoutDataLoss() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ctx.getSharedPreferences("zeelux_winding_arrow_escape_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().putString(
            "progress_v1",
            """{"highestUnlockedLevel":14,"totalEscapedArrows":210,"bestStreak":9,"records":{"1":{"levelNumber":1,"stars":3,"bestHeartsLeft":3,"bestTimeSec":19,"completedCount":1},"13":{"levelNumber":13,"stars":2,"bestHeartsLeft":2,"bestTimeSec":54,"completedCount":1}},"settings":{"musicEnabled":true,"musicVolume":0.42,"sfxEnabled":false,"sfxVolume":0.7,"vibrationEnabled":true}}"""
        ).apply()

        val migrated = ProgressStorage(ctx).load()
        assertEquals(14, migrated.highestUnlockedLevel)
        assertEquals(210, migrated.totalEscapedArrows)
        assertEquals(2, migrated.completedCount)
        assertEquals(SavedEscapeProgress.DEFAULT_HINTS, migrated.hintsRemaining)
        assertTrue(migrated.settings.dottedTrailEnabled)
        assertEquals(BackgroundPreset.PURE_WHITE, migrated.settings.backgroundPreset)
        assertTrue(BackgroundPreset.PURE_WHITE.name in migrated.unlockedThemes)
    }
}
